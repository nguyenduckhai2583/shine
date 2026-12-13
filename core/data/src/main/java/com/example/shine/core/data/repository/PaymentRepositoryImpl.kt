package com.example.shine.core.data.repository

import android.app.Activity
import com.example.shine.core.common.di.IoDispatcher
import com.example.shine.core.common.util.suspendRunCatching
import com.example.shine.core.data.payment.PaymentEventHandler
import com.example.shine.core.data.payment.toDomain
import com.example.shine.core.data.payment.toPaymentError
import com.example.shine.core.model.PaymentEntitlement
import com.example.shine.core.model.PaymentError
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PaymentStatus
import com.example.shine.core.network.PaymentApi
import com.example.shine.core.network.dto.VerifyPurchaseRequestDto
import com.example.shine.core.network.dto.toDomain
import com.example.shine.core.payment.engine.PaymentEngine
import com.example.shine.core.payment.model.BillingError
import com.example.shine.core.payment.model.BillingException
import com.example.shine.core.payment.model.PaymentEvent
import com.example.shine.core.payment.model.ProductPurchase
import com.example.shine.core.session.SessionManager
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
) : PaymentRepository, PaymentEventHandler {

    private val _products = MutableStateFlow<List<PaymentProduct>>(emptyList())
    override val products: StateFlow<List<PaymentProduct>> = _products.asStateFlow()

    private val _entitlement = MutableStateFlow(PaymentEntitlement())
    override val entitlement: StateFlow<PaymentEntitlement> = _entitlement.asStateFlow()

    private val _paymentStatus = MutableStateFlow<PaymentStatus>(PaymentStatus.Idle)
    override val paymentStatus: StateFlow<PaymentStatus> = _paymentStatus.asStateFlow()

    override suspend fun loadCatalog(): Result<Unit> = withContext(ioDispatcher) {
        val productIds = suspendRunCatching { paymentApi.getProductIds().productIds }
            .getOrElse { return@withContext Result.failure(it) }

        paymentEngine.queryProducts(productIds)
            .onSuccess { loadedProducts ->
                _products.value = loadedProducts.map { it.toDomain() }
            }
            .map { }
    }

    override suspend fun purchase(
        activity: Activity,
        product: PaymentProduct,
    ) {
        val userId = sessionManager.currentUserId() ?: return
        val basePlanId = (product as? PaymentProduct.Subscription)?.basePlanId

        paymentEngine.launchPurchase(
            activity = activity,
            productId = product.productId,
            obfuscatedUserId = userId,
            basePlanId = basePlanId,
        ).onFailure { throwable ->
            _paymentStatus.value = PaymentStatus.Failed(throwable.toPaymentError())
        }
    }

    override fun clearPaymentStatus() {
        _paymentStatus.update { current ->
            (current as? PaymentStatus.Verifying) ?: PaymentStatus.Idle
        }
    }

    override suspend fun onPaymentEvent(event: PaymentEvent) {
        when (event) {
            is PaymentEvent.Purchased -> handlePurchased(event.purchase)
            PaymentEvent.AlreadyOwned -> refreshEntitlementAndRecoverPurchases()
            is PaymentEvent.Pending -> _paymentStatus.value = PaymentStatus.Pending(event.productId)
            PaymentEvent.UserCancelled -> _paymentStatus.value = PaymentStatus.Idle
            is PaymentEvent.Failed -> _paymentStatus.value = PaymentStatus.Failed(event.error.toDomain())
        }
    }

    override suspend fun refreshEntitlementAndRecoverPurchases(): Result<Unit> =
        withContext(ioDispatcher) {
            val userId = sessionManager.currentUserId() ?: return@withContext Result.success(Unit)

            val entitlementResult = suspendRunCatching {
                _entitlement.value = paymentApi.getEntitlement().toDomain()
            }

            paymentEngine.queryActivePurchases()
                .onSuccess { activePurchases ->
                    for (purchase in activePurchases) {
                        val productId = purchase.primaryProductId
                        if (
                            !purchase.isPending &&
                            (productId != null) &&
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
        _paymentStatus.value = PaymentStatus.Idle
        paymentEngine.disconnect()
    }

    private suspend fun handlePurchased(purchase: ProductPurchase) {
        val userId = sessionManager.currentUserId() ?: return
        if (!purchase.belongsToUser(userId)) return

        val productId = purchase.primaryProductId
        if (productId == null) {
            _paymentStatus.value = PaymentStatus.Failed(PaymentError.ProductUnavailable)
            return
        }

        _paymentStatus.value = PaymentStatus.Verifying(productId)
        verifyAndFinalize(purchase, productId)
            .onSuccess { _paymentStatus.value = PaymentStatus.Succeeded(productId) }
            .onFailure { error -> _paymentStatus.value = PaymentStatus.Failed(error.toPaymentError()) }
    }

    private suspend fun verifyAndFinalize(
        purchase: ProductPurchase,
        productId: String,
    ): Result<Unit> = withContext(ioDispatcher) {
        suspendRunCatching {
            val verification = paymentApi.verifyPurchase(
                VerifyPurchaseRequestDto(
                    purchaseToken = purchase.token,
                    productId = productId,
                ),
            )

            if (!verification.verified) {
                throw BillingException(BillingError.TransactionFailed)
            }

            _entitlement.value = verification.toDomain()

            paymentEngine.finalizePurchase(purchase).getOrThrow()
        }
    }
}
