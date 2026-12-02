package com.example.shine.core.data.repository

import android.app.Activity
import com.example.shine.core.common.di.IoDispatcher
import com.example.shine.core.common.util.suspendRunCatching
import com.example.shine.core.datastore.SessionManager
import com.example.shine.core.model.BillingUpdate
import com.example.shine.core.model.PaymentEntitlement
import com.example.shine.core.model.PaymentError
import com.example.shine.core.model.PaymentException
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PaymentType
import com.example.shine.core.model.PlayPurchase
import com.example.shine.core.model.PurchaseStatus
import com.example.shine.core.network.PaymentApi
import com.example.shine.core.network.dto.VerifyPurchaseRequestDto
import com.example.shine.core.payment.engine.PaymentEngine
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PaymentRepositoryImpl @Inject constructor(
    private val paymentEngine: PaymentEngine,
    private val paymentApi: PaymentApi,
    private val sessionManager: SessionManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : PaymentRepository {

    override val paymentType: PaymentType
        get() = paymentEngine.type

    private val _products = MutableStateFlow<List<PaymentProduct>>(emptyList())
    override val products: StateFlow<List<PaymentProduct>> = _products.asStateFlow()

    private val _entitlement = MutableStateFlow(PaymentEntitlement())
    override val entitlement: StateFlow<PaymentEntitlement> = _entitlement.asStateFlow()

    private val _purchaseStatus = MutableStateFlow<PurchaseStatus>(PurchaseStatus.Idle)
    override val purchaseStatus: StateFlow<PurchaseStatus> = _purchaseStatus.asStateFlow()

    override suspend fun loadCatalog(): Result<Unit> = withContext(ioDispatcher) {
        val productIds = suspendRunCatching { paymentApi.getProductIds().productIds }
            .getOrElse { return@withContext Result.failure(it) }

        paymentEngine.queryProducts(productIds)
            .onSuccess { loadedProducts ->
                _products.value = loadedProducts
            }
            .map {}
    }

    override suspend fun purchase(
        activity: Activity,
        product: PaymentProduct,
    ) {
        val userId = sessionManager.currentUserId() ?: return
        paymentEngine.launchPurchase(
            activity = activity,
            product = product,
            obfuscatedUserId = userId,
        ).onFailure { throwable ->
            _purchaseStatus.value = PurchaseStatus.Failed(throwable.toPaymentError())
        }
    }

    override fun clearPurchaseStatus() {
        _purchaseStatus.update { current ->
            current as? PurchaseStatus.Verifying ?: PurchaseStatus.Idle
        }
    }

    override suspend fun onBillingUpdate(update: BillingUpdate) {
        when (update) {
            is BillingUpdate.Purchased -> handlePurchased(update.purchase)
            BillingUpdate.AlreadyOwned -> refreshEntitlementAndRecoverPurchases()
            is BillingUpdate.Pending -> _purchaseStatus.value = PurchaseStatus.Pending(update.productId)
            BillingUpdate.UserCancelled -> _purchaseStatus.value = PurchaseStatus.Idle
            is BillingUpdate.Failed -> _purchaseStatus.value = PurchaseStatus.Failed(update.error)
        }
    }

    override suspend fun refreshEntitlementAndRecoverPurchases(): Result<Unit> =
        withContext(ioDispatcher) {
            val userId = sessionManager.currentUserId() ?: return@withContext Result.success(Unit)

            // 1. Trust Backend ONLY as the Single Source of Truth for Entitlement
            val entitlementResult = suspendRunCatching { paymentApi.getEntitlement() }
                .onSuccess { response ->
                    _entitlement.value = PaymentEntitlement(
                        ownedProductIds = response.ownedProductIds.toSet(),
                        balance = response.balance,
                    )
                }
                .map {}

            // 2. Crash / Pending Recovery: check Play Store only for unfinalized purchases
            // belonging to this user and forward them to Backend for verification.
            paymentEngine.queryActivePurchases()
                .onSuccess { activePurchases ->
                    for (purchase in activePurchases) {
                        val productId = purchase.primaryProductId
                        if (
                            !purchase.isPending &&
                            productId != null &&
                            paymentEngine.needsFinalization(purchase) &&
                            purchase.belongsToUser(userId)
                        ) {
                            verifyAndFinalize(purchase, productId)
                        }
                    }
                }

            entitlementResult
        }

    override fun clearSession() {
        _products.value = emptyList()
        _entitlement.value = PaymentEntitlement()
        _purchaseStatus.value = PurchaseStatus.Idle
        paymentEngine.disconnect()
    }

    private suspend fun handlePurchased(purchase: PlayPurchase) {
        val userId = sessionManager.currentUserId() ?: return
        if (!purchase.belongsToUser(userId)) return

        val productId = purchase.primaryProductId
        if (productId == null) {
            _purchaseStatus.value = PurchaseStatus.Failed(PaymentError.ProductUnavailable)
            return
        }

        _purchaseStatus.value = PurchaseStatus.Verifying(productId)
        verifyAndFinalize(purchase, productId)
            .onSuccess { _purchaseStatus.value = PurchaseStatus.Succeeded(productId) }
            .onFailure { error -> _purchaseStatus.value = PurchaseStatus.Failed(error.toPaymentError()) }
    }

    private suspend fun verifyAndFinalize(
        purchase: PlayPurchase,
        productId: String,
    ): Result<Unit> = withContext(ioDispatcher) {
        suspendRunCatching {
            val verification = paymentApi.verifyPurchase(
                VerifyPurchaseRequestDto(
                    purchaseToken = purchase.token,
                    productId = productId,
                    paymentType = paymentEngine.type.name,
                ),
            )

            if (!verification.verified) {
                throw PaymentException(PaymentError.TransactionFailed)
            }

            _entitlement.value = PaymentEntitlement(
                ownedProductIds = verification.ownedProductIds.toSet(),
                balance = verification.balance,
            )

            paymentEngine.finalizePurchase(purchase)
            Unit
        }
    }

    private fun Throwable.toPaymentError(): PaymentError = when (this) {
        is PaymentException -> error
        else -> PaymentError.TransactionFailed
    }
}
