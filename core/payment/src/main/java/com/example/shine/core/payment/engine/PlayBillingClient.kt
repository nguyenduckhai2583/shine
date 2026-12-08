package com.example.shine.core.payment.engine

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.consumePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.example.shine.core.common.di.MainDispatcher
import com.example.shine.core.model.BillingUpdate
import com.example.shine.core.model.PaymentError
import com.example.shine.core.model.PaymentException
import com.example.shine.core.model.PlayPurchase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

internal interface PlayBillingClient {
    val updates: Flow<BillingUpdate>

    suspend fun queryProductDetails(
        productType: String,
        productIds: List<String>,
    ): Result<List<ProductDetails>>

    suspend fun queryPurchases(productType: String): Result<List<PlayPurchase>>

    suspend fun launchBillingFlow(
        activity: Activity,
        productId: String,
        obfuscatedUserId: String,
        configureProductParams: BillingFlowParams.ProductDetailsParams.Builder.(ProductDetails) -> Unit = {},
        configureFlowParams: BillingFlowParams.Builder.() -> Unit = {},
    ): Result<Unit>

    suspend fun acknowledge(purchaseToken: String): Result<Unit>

    suspend fun consume(purchaseToken: String): Result<Unit>

    fun disconnect()
}

@Singleton
internal class DefaultPlayBillingClient @Inject constructor(
    @ApplicationContext context: Context,
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : PlayBillingClient {
    private val _updates = MutableSharedFlow<BillingUpdate>(extraBufferCapacity = 16)
    override val updates: SharedFlow<BillingUpdate> = _updates.asSharedFlow()

    private val productDetailsCache = MutableStateFlow<Map<String, ProductDetails>>(emptyMap())
    private val connectMutex = Mutex()

    private val billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(::onPurchasesUpdated)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build(),
        )
        .enableAutoServiceReconnection()
        .build()

    override suspend fun queryProductDetails(
        productType: String,
        productIds: List<String>,
    ): Result<List<ProductDetails>> {
        if (productIds.isEmpty()) return Result.success(emptyList())
        ensureConnected().onFailure { error -> return Result.failure(error) }

        val products = productIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(productType)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        val result = billingClient.queryProductDetails(params)
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            return Result.failure(PaymentException(result.billingResult.toPaymentError()))
        }

        val details = result.productDetailsList.orEmpty()
        if (details.isNotEmpty()) {
            productDetailsCache.update { current ->
                current + details.associateBy { it.productId }
            }
        }
        return Result.success(details)
    }

    override suspend fun queryPurchases(productType: String): Result<List<PlayPurchase>> {
        ensureConnected().onFailure { error -> return Result.failure(error) }

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(productType)
            .build()

        val result = billingClient.queryPurchasesAsync(params)
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            return Result.failure(PaymentException(result.billingResult.toPaymentError()))
        }

        val purchases = result.purchasesList.mapNotNull { purchase ->
            purchase.toPlayPurchaseOrNull()
        }
        return Result.success(purchases)
    }

    override suspend fun launchBillingFlow(
        activity: Activity,
        productId: String,
        obfuscatedUserId: String,
        configureProductParams: BillingFlowParams.ProductDetailsParams.Builder.(ProductDetails) -> Unit,
        configureFlowParams: BillingFlowParams.Builder.() -> Unit,
    ): Result<Unit> {
        ensureConnected().onFailure { error -> return Result.failure(error) }

        val productDetails = productDetailsCache.value[productId] ?: return Result.failure(
            PaymentException(PaymentError.ProductUnavailable),
        )

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .apply { configureProductParams(productDetails) }
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .setObfuscatedAccountId(obfuscatedUserId)
            .apply(configureFlowParams)
            .build()

        val billingResult = withContext(mainDispatcher) {
            billingClient.launchBillingFlow(activity, flowParams)
        }
        return billingResult.toPaymentResult()
    }

    override suspend fun acknowledge(purchaseToken: String): Result<Unit> {
        ensureConnected().onFailure { error -> return Result.failure(error) }

        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()

        return billingClient.acknowledgePurchase(params).toPaymentResult()
    }

    override suspend fun consume(purchaseToken: String): Result<Unit> {
        ensureConnected().onFailure { error -> return Result.failure(error) }

        val params = ConsumeParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()

        return billingClient.consumePurchase(params).billingResult.toPaymentResult()
    }

    override fun disconnect() {
        productDetailsCache.value = emptyMap()
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }

    private suspend fun ensureConnected(): Result<Unit> = connectMutex.withLock {
        if (billingClient.isReady) {
            return@withLock Result.success(Unit)
        }

        suspendCancellableCoroutine { continuation ->
            billingClient.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(billingResult: BillingResult) {
                        if (!continuation.isActive) return
                        continuation.resume(billingResult.toPaymentResult())
                    }

                    override fun onBillingServiceDisconnected() {
                        if (continuation.isActive) {
                            continuation.resume(Result.failure(PaymentException(PaymentError.TransactionFailed)))
                        }
                    }
                },
            )
        }
    }

    private fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                for (purchase in purchases.orEmpty()) {
                    val mapped = purchase.toPlayPurchaseOrNull() ?: continue

                    if (mapped.isPending) {
                        val productId = mapped.primaryProductId
                        if (productId != null) {
                            _updates.tryEmit(BillingUpdate.Pending(productId))
                        }
                    } else {
                        _updates.tryEmit(BillingUpdate.Purchased(mapped))
                    }
                }
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _updates.tryEmit(BillingUpdate.UserCancelled)
            }

            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _updates.tryEmit(BillingUpdate.AlreadyOwned)
            }

            else -> {
                _updates.tryEmit(BillingUpdate.Failed(billingResult.toPaymentError()))
            }
        }
    }
}

internal fun BillingResult.toPaymentError(): PaymentError {
    when (onPurchasesUpdatedSubResponseCode) {
        BillingClient.OnPurchasesUpdatedSubResponseCode.USER_INELIGIBLE -> {
            return PaymentError.ProductUnavailable
        }

        BillingClient.OnPurchasesUpdatedSubResponseCode.PAYMENT_DECLINED_DUE_TO_INSUFFICIENT_FUNDS -> {
            return PaymentError.TransactionFailed
        }
    }

    return when (responseCode) {
        BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
        BillingClient.BillingResponseCode.FEATURE_NOT_SUPPORTED,
        -> PaymentError.BillingUnavailable

        BillingClient.BillingResponseCode.ITEM_UNAVAILABLE -> PaymentError.ProductUnavailable

        else -> PaymentError.TransactionFailed
    }
}

internal fun BillingResult.toPaymentResult(): Result<Unit> =
    if (responseCode == BillingClient.BillingResponseCode.OK) {
        Result.success(Unit)
    } else {
        Result.failure(PaymentException(toPaymentError()))
    }

internal fun Purchase.toPlayPurchaseOrNull(): PlayPurchase? {
    val isPending = when (purchaseState) {
        Purchase.PurchaseState.PURCHASED -> false
        Purchase.PurchaseState.PENDING -> true
        else -> return null
    }
    return PlayPurchase(
        token = purchaseToken,
        productIds = products,
        isAcknowledged = isAcknowledged,
        isPending = isPending,
        obfuscatedAccountId = accountIdentifiers?.obfuscatedAccountId,
    )
}
