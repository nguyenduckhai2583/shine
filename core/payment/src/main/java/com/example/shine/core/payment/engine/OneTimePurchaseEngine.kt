package com.example.shine.core.payment.engine

import android.app.Activity
import com.example.shine.core.payment.model.BillingRequest
import com.example.shine.core.payment.model.BillingProductType
import com.example.shine.core.payment.model.PaymentEvent
import com.example.shine.core.payment.model.ProductInfo
import com.example.shine.core.payment.model.ProductPurchase
import kotlinx.coroutines.flow.Flow

internal abstract class OneTimePurchaseEngine(
    protected val client: PlayBillingClient,
) : PaymentEngine {

    override val events: Flow<PaymentEvent> = client.events

    override suspend fun queryProducts(productIds: List<String>): Result<List<ProductInfo>> =
        client.queryOneTimeProducts(productIds)

    override suspend fun queryActivePurchases(): Result<List<ProductPurchase>> =
        client.queryPurchases(BillingProductType.INAPP)

    override suspend fun launchPurchase(
        activity: Activity,
        productId: String,
        obfuscatedUserId: String,
        basePlanId: String?,
    ): Result<Unit> = client.launchBillingFlow(
        activity = activity,
        request = BillingRequest.OneTime(
            productId = productId,
            obfuscatedUserId = obfuscatedUserId,
        ),
    )

    override fun disconnect() {
        client.disconnect()
    }
}
