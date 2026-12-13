package com.example.shine.core.payment.engine

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingFlowParams.ProductDetailsParams.SubscriptionProductReplacementParams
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
import com.example.shine.core.payment.mapper.findOneTimeOfferToken
import com.example.shine.core.payment.mapper.findSubscriptionOfferToken
import com.example.shine.core.payment.mapper.toError
import com.example.shine.core.payment.mapper.toOneTimeProductInfo
import com.example.shine.core.payment.mapper.toProductPurchaseOrNull
import com.example.shine.core.payment.mapper.toResult
import com.example.shine.core.payment.mapper.toSubscriptionProductInfos
import com.example.shine.core.payment.model.BillingError
import com.example.shine.core.payment.model.BillingException
import com.example.shine.core.payment.model.PaymentEvent
import com.example.shine.core.payment.model.ProductInfo
import com.example.shine.core.payment.model.ProductPurchase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

internal enum class BillingProductType {
    INAPP,
    SUBS,
}

internal data class BillingReplacement(
    val oldProductId: String,
    val oldPurchaseToken: String,
)

internal sealed interface BillingFlowRequest {
    val productType: BillingProductType
    val productId: String
    val obfuscatedUserId: String

    data class OneTime(
        override val productId: String,
        override val obfuscatedUserId: String,
    ) : BillingFlowRequest {
        override val productType: BillingProductType = BillingProductType.INAPP
    }

    data class Subscription(
        override val productId: String,
        override val obfuscatedUserId: String,
        val basePlanId: String?,
        val replacement: BillingReplacement? = null,
    ) : BillingFlowRequest {
        override val productType: BillingProductType = BillingProductType.SUBS
    }
}

internal interface PlayBillingClient {
    val events: Flow<PaymentEvent>

    suspend fun queryOneTimeProducts(productIds: List<String>): Result<List<ProductInfo.OneTime>>

    suspend fun querySubscriptionProducts(productIds: List<String>): Result<List<ProductInfo.Subscription>>

    suspend fun queryPurchases(productType: BillingProductType): Result<List<ProductPurchase>>

    suspend fun launchBillingFlow(
        activity: Activity,
        request: BillingFlowRequest,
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
    private val _events = MutableSharedFlow<PaymentEvent>(extraBufferCapacity = 16)
    override val events: SharedFlow<PaymentEvent> = _events.asSharedFlow()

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

    override suspend fun queryOneTimeProducts(
        productIds: List<String>,
    ): Result<List<ProductInfo.OneTime>> =
        queryProductDetails(BillingProductType.INAPP, productIds)
            .map { list -> list.mapNotNull { it.toOneTimeProductInfo() } }

    override suspend fun querySubscriptionProducts(
        productIds: List<String>,
    ): Result<List<ProductInfo.Subscription>> =
        queryProductDetails(BillingProductType.SUBS, productIds)
            .map { list -> list.flatMap { it.toSubscriptionProductInfos() } }

    override suspend fun queryPurchases(
        productType: BillingProductType,
    ): Result<List<ProductPurchase>> {
        ensureConnected().onFailure { error -> return Result.failure(error) }

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(productType.toPlayProductType())
            .build()

        val (billingResult, purchasesList) = billingClient.queryPurchasesAsync(params)
        if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            return Result.failure(BillingException(billingResult.toError()))
        }

        val purchases = purchasesList.mapNotNull { purchase ->
            purchase.toProductPurchaseOrNull()
        }
        return Result.success(purchases)
    }

    override suspend fun launchBillingFlow(
        activity: Activity,
        request: BillingFlowRequest,
    ): Result<Unit> {
        val details = queryProductDetails(request.productType, listOf(request.productId))
            .getOrElse { error -> return Result.failure(error) }

        val productDetails = details.firstOrNull { it.productId == request.productId }
            ?: return Result.failure(BillingException(BillingError.ProductUnavailable))

        val offerToken = when (request) {
            is BillingFlowRequest.OneTime -> productDetails.findOneTimeOfferToken()
            is BillingFlowRequest.Subscription -> productDetails.findSubscriptionOfferToken(request.basePlanId)
                ?: return Result.failure(BillingException(BillingError.ProductUnavailable))
        }

        val replacement = (request as? BillingFlowRequest.Subscription)?.replacement

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .apply {
                offerToken?.takeIf(String::isNotBlank)?.let(::setOfferToken)
                replacement?.let { (oldProductId, _) ->
                    setSubscriptionProductReplacementParams(
                        SubscriptionProductReplacementParams.newBuilder()
                            .setOldProductId(oldProductId)
                            .setReplacementMode(
                                SubscriptionProductReplacementParams.ReplacementMode.WITH_TIME_PRORATION,
                            )
                            .build(),
                    )
                }
            }
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .setObfuscatedAccountId(request.obfuscatedUserId)
            .apply {
                replacement?.let { (_, oldPurchaseToken) ->
                    setSubscriptionUpdateParams(
                        BillingFlowParams.SubscriptionUpdateParams.newBuilder()
                            .setOldPurchaseToken(oldPurchaseToken)
                            .build(),
                    )
                }
            }
            .build()

        val billingResult = withContext(mainDispatcher) {
            billingClient.launchBillingFlow(activity, flowParams)
        }
        return when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK,
            BillingClient.BillingResponseCode.USER_CANCELED,
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED,
            -> Result.success(Unit)

            else -> billingResult.toResult()
        }
    }

    override suspend fun acknowledge(purchaseToken: String): Result<Unit> {
        ensureConnected().onFailure { error -> return Result.failure(error) }

        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()

        return billingClient.acknowledgePurchase(params).toResult()
    }

    override suspend fun consume(purchaseToken: String): Result<Unit> {
        ensureConnected().onFailure { error -> return Result.failure(error) }

        val params = ConsumeParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()

        return billingClient.consumePurchase(params).billingResult.toResult()
    }

    override fun disconnect() {
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }

    private suspend fun queryProductDetails(
        productType: BillingProductType,
        productIds: List<String>,
    ): Result<List<ProductDetails>> {
        if (productIds.isEmpty()) return Result.success(emptyList())
        ensureConnected().onFailure { error -> return Result.failure(error) }

        val playProductType = productType.toPlayProductType()
        val products = productIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(playProductType)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        val (billingResult, productDetailsList) = billingClient.queryProductDetails(params)
        if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            return Result.failure(BillingException(billingResult.toError()))
        }

        return Result.success(productDetailsList.orEmpty())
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
                        continuation.resume(billingResult.toResult())
                    }

                    override fun onBillingServiceDisconnected() {
                        if (continuation.isActive) {
                            continuation.resume(Result.failure(BillingException(BillingError.TransactionFailed)))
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
                    val mapped = purchase.toProductPurchaseOrNull() ?: continue

                    if (mapped.isPending) {
                        mapped.primaryProductId?.let { productId ->
                            _events.tryEmit(PaymentEvent.Pending(productId))
                        }
                    } else {
                        _events.tryEmit(PaymentEvent.Purchased(mapped))
                    }
                }
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _events.tryEmit(PaymentEvent.UserCancelled)
            }

            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _events.tryEmit(PaymentEvent.AlreadyOwned)
            }

            else -> {
                _events.tryEmit(PaymentEvent.Failed(billingResult.toError()))
            }
        }
    }

    private fun BillingProductType.toPlayProductType(): String = when (this) {
        BillingProductType.INAPP -> BillingClient.ProductType.INAPP
        BillingProductType.SUBS -> BillingClient.ProductType.SUBS
    }
}
