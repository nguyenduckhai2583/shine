package com.example.shine.core.data.testdoubles

import android.app.Activity
import com.example.shine.core.payment.engine.PaymentEngine
import com.example.shine.core.payment.model.PaymentEvent
import com.example.shine.core.payment.model.ProductInfo
import com.example.shine.core.payment.model.ProductPurchase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class FakePaymentEngine(
    private val mode: PurchaseMode = PurchaseMode.SUBSCRIPTION,
) : PaymentEngine {

    enum class PurchaseMode {
        CONSUMABLE,
        NON_CONSUMABLE,
        SUBSCRIPTION,
    }

    private val _events = MutableSharedFlow<PaymentEvent>(extraBufferCapacity = 16)
    override val events: SharedFlow<PaymentEvent> = _events.asSharedFlow()

    var queryProductsResult: Result<List<ProductInfo>> = Result.success(emptyList())
    var activePurchasesResult: Result<List<ProductPurchase>> = Result.success(emptyList())
    var launchResult: Result<Unit> = Result.success(Unit)
    var finalizeResult: Result<Unit> = Result.success(Unit)

    data class LaunchRequest(
        val productId: String,
        val basePlanId: String?,
        val obfuscatedUserId: String,
    )

    var lastQueriedProductIds: List<String> = emptyList()
        private set
    val launchRequests = mutableListOf<LaunchRequest>()
    val finalizedTokens = mutableListOf<String>()
    var queryActivePurchasesCalls: Int = 0
        private set
    var disconnectCalls: Int = 0
        private set

    fun emitEvent(event: PaymentEvent) {
        _events.tryEmit(event)
    }

    override suspend fun queryProducts(productIds: List<String>): Result<List<ProductInfo>> {
        lastQueriedProductIds = productIds
        return queryProductsResult
    }

    override suspend fun queryActivePurchases(): Result<List<ProductPurchase>> {
        queryActivePurchasesCalls += 1
        return activePurchasesResult
    }

    override suspend fun launchPurchase(
        activity: Activity,
        productId: String,
        obfuscatedUserId: String,
        basePlanId: String?,
    ): Result<Unit> {
        launchRequests += LaunchRequest(
            productId = productId,
            basePlanId = basePlanId,
            obfuscatedUserId = obfuscatedUserId,
        )
        return launchResult
    }

    override fun needsFinalization(purchase: ProductPurchase): Boolean =
        !purchase.isPending && ((mode == PurchaseMode.CONSUMABLE) || !purchase.isAcknowledged)

    override suspend fun finalizePurchase(purchase: ProductPurchase): Result<Unit> {
        finalizedTokens += purchase.token
        return finalizeResult
    }

    override fun disconnect() {
        disconnectCalls += 1
    }
}
