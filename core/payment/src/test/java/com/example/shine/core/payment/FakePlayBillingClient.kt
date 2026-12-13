package com.example.shine.core.payment

import android.app.Activity
import com.example.shine.core.payment.engine.BillingFlowRequest
import com.example.shine.core.payment.engine.BillingProductType
import com.example.shine.core.payment.engine.PlayBillingClient
import com.example.shine.core.payment.model.PaymentEvent
import com.example.shine.core.payment.model.ProductInfo
import com.example.shine.core.payment.model.ProductPurchase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

internal class FakePlayBillingClient : PlayBillingClient {

    private val _events = MutableSharedFlow<PaymentEvent>(extraBufferCapacity = 16)
    override val events: Flow<PaymentEvent> = _events

    var oneTimeProductsResult: Result<List<ProductInfo.OneTime>> = Result.success(emptyList())
    var subscriptionProductsResult: Result<List<ProductInfo.Subscription>> = Result.success(emptyList())
    var purchasesResult: Result<List<ProductPurchase>> = Result.success(emptyList())
    var launchBillingFlowResult: Result<Unit> = Result.success(Unit)
    var acknowledgeResult: Result<Unit> = Result.success(Unit)
    var consumeResult: Result<Unit> = Result.success(Unit)

    var lastFlowRequest: BillingFlowRequest? = null
        private set
    val queriedProductTypes = mutableListOf<BillingProductType>()
    val acknowledgedTokens = mutableListOf<String>()
    val consumedTokens = mutableListOf<String>()
    var isDisconnected: Boolean = false
        private set

    suspend fun emitEvent(event: PaymentEvent) {
        _events.emit(event)
    }

    override suspend fun queryOneTimeProducts(
        productIds: List<String>,
    ): Result<List<ProductInfo.OneTime>> {
        queriedProductTypes += BillingProductType.INAPP
        return oneTimeProductsResult
    }

    override suspend fun querySubscriptionProducts(
        productIds: List<String>,
    ): Result<List<ProductInfo.Subscription>> {
        queriedProductTypes += BillingProductType.SUBS
        return subscriptionProductsResult
    }

    override suspend fun queryPurchases(
        productType: BillingProductType,
    ): Result<List<ProductPurchase>> {
        queriedProductTypes += productType
        return purchasesResult
    }

    override suspend fun launchBillingFlow(
        activity: Activity,
        request: BillingFlowRequest,
    ): Result<Unit> {
        lastFlowRequest = request
        return launchBillingFlowResult
    }

    override suspend fun acknowledge(purchaseToken: String): Result<Unit> {
        acknowledgedTokens += purchaseToken
        return acknowledgeResult
    }

    override suspend fun consume(purchaseToken: String): Result<Unit> {
        consumedTokens += purchaseToken
        return consumeResult
    }

    override fun disconnect() {
        isDisconnected = true
    }
}
