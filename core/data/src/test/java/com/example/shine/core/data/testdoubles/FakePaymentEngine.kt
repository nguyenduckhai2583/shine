package com.example.shine.core.data.testdoubles

import android.app.Activity
import com.example.shine.core.model.BillingUpdate
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PaymentType
import com.example.shine.core.model.PlayPurchase
import com.example.shine.core.payment.engine.PaymentEngine
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class FakePaymentEngine(
    override val type: PaymentType = PaymentType.SUBSCRIPTION,
) : PaymentEngine {

    private val _updates = MutableSharedFlow<BillingUpdate>(extraBufferCapacity = 16)
    override val updates: SharedFlow<BillingUpdate> = _updates.asSharedFlow()

    var queryProductsResult: Result<List<PaymentProduct>> = Result.success(emptyList())
    var activePurchasesResult: Result<List<PlayPurchase>> = Result.success(emptyList())
    var launchResult: Result<Unit> = Result.success(Unit)
    var finalizeResult: Result<Unit> = Result.success(Unit)

    data class LaunchRequest(
        val id: String,
        val productId: String,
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

    fun emitUpdate(update: BillingUpdate) {
        _updates.tryEmit(update)
    }

    override suspend fun queryProducts(productIds: List<String>): Result<List<PaymentProduct>> {
        lastQueriedProductIds = productIds
        return queryProductsResult
    }

    override suspend fun queryActivePurchases(): Result<List<PlayPurchase>> {
        queryActivePurchasesCalls += 1
        return activePurchasesResult
    }

    override suspend fun launchPurchase(
        activity: Activity,
        product: PaymentProduct,
        obfuscatedUserId: String,
    ): Result<Unit> {
        launchRequests += LaunchRequest(product.id, product.productId, obfuscatedUserId)
        return launchResult
    }

    override fun needsFinalization(purchase: PlayPurchase): Boolean =
        !purchase.isPending && (type == PaymentType.CONSUMABLE || !purchase.isAcknowledged)

    override suspend fun finalizePurchase(purchase: PlayPurchase): Result<Unit> {
        finalizedTokens += purchase.token
        return finalizeResult
    }

    override fun disconnect() {
        disconnectCalls += 1
    }
}
