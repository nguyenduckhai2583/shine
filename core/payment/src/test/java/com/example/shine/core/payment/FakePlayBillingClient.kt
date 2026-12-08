package com.example.shine.core.payment

import android.app.Activity
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.ProductDetails
import com.example.shine.core.model.BillingUpdate
import com.example.shine.core.model.PlayPurchase
import com.example.shine.core.payment.engine.PlayBillingClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

internal class FakePlayBillingClient : PlayBillingClient {

    private val _updates = MutableSharedFlow<BillingUpdate>(extraBufferCapacity = 16)
    override val updates: Flow<BillingUpdate> = _updates

    var productDetailsResult: Result<List<ProductDetails>> = Result.success(emptyList())
    var purchasesResult: Result<List<PlayPurchase>> = Result.success(emptyList())
    var launchBillingFlowResult: Result<Unit> = Result.success(Unit)
    var acknowledgeResult: Result<Unit> = Result.success(Unit)
    var consumeResult: Result<Unit> = Result.success(Unit)

    var lastLaunchedProductId: String? = null
        private set
    var lastObfuscatedUserId: String? = null
        private set
    var lastProductConfigBlock: (BillingFlowParams.ProductDetailsParams.Builder.(ProductDetails) -> Unit)? = null
        private set
    var lastFlowConfigBlock: (BillingFlowParams.Builder.() -> Unit)? = null
        private set

    val queriedProductTypes = mutableListOf<String>()
    val acknowledgedTokens = mutableListOf<String>()
    val consumedTokens = mutableListOf<String>()
    var isDisconnected: Boolean = false
        private set

    suspend fun emitUpdate(update: BillingUpdate) {
        _updates.emit(update)
    }

    override suspend fun queryProductDetails(
        productType: String,
        productIds: List<String>,
    ): Result<List<ProductDetails>> {
        queriedProductTypes += productType
        return productDetailsResult
    }

    override suspend fun queryPurchases(productType: String): Result<List<PlayPurchase>> {
        queriedProductTypes += productType
        return purchasesResult
    }

    override suspend fun launchBillingFlow(
        activity: Activity,
        productId: String,
        obfuscatedUserId: String,
        configureProductParams: BillingFlowParams.ProductDetailsParams.Builder.(ProductDetails) -> Unit,
        configureFlowParams: BillingFlowParams.Builder.() -> Unit,
    ): Result<Unit> {
        lastLaunchedProductId = productId
        lastObfuscatedUserId = obfuscatedUserId
        lastProductConfigBlock = configureProductParams
        lastFlowConfigBlock = configureFlowParams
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
