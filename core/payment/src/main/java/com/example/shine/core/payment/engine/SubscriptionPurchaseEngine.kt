package com.example.shine.core.payment.engine

import android.app.Activity
import com.example.shine.core.payment.model.BillingRequest
import com.example.shine.core.payment.model.BillingProductType
import com.example.shine.core.payment.model.BillingReplacement
import com.example.shine.core.payment.model.PaymentEvent
import com.example.shine.core.payment.model.ProductInfo
import com.example.shine.core.payment.model.ProductPurchase
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class SubscriptionPurchaseEngine @Inject constructor(
    private val client: PlayBillingClient,
) : PaymentEngine {

    override val events: Flow<PaymentEvent> get() = client.events

    override suspend fun queryProducts(productIds: List<String>): Result<List<ProductInfo>> =
        client.querySubscriptionProducts(productIds)

    override suspend fun queryActivePurchases(): Result<List<ProductPurchase>> =
        client.queryPurchases(BillingProductType.SUBS)

    override suspend fun launchPurchase(
        activity: Activity,
        productId: String,
        obfuscatedUserId: String,
        basePlanId: String?,
    ): Result<Unit> {
        val activePurchases = queryActivePurchases().getOrElse { error ->
            return Result.failure(error)
        }
        val replacement = resolveSubscriptionReplacement(activePurchases, obfuscatedUserId)

        return client.launchBillingFlow(
            activity = activity,
            request = BillingRequest.Subscription(
                productId = productId,
                obfuscatedUserId = obfuscatedUserId,
                basePlanId = basePlanId,
                replacement = replacement,
            ),
        )
    }

    override fun needsFinalization(purchase: ProductPurchase): Boolean =
        !purchase.isPending && !purchase.isAcknowledged

    override suspend fun finalizePurchase(purchase: ProductPurchase): Result<Unit> =
        if (purchase.isAcknowledged) Result.success(Unit) else client.acknowledge(purchase.token)

    override fun disconnect() {
        client.disconnect()
    }
}

internal fun resolveSubscriptionReplacement(
    activePurchases: List<ProductPurchase>,
    obfuscatedUserId: String,
): BillingReplacement? = activePurchases.firstNotNullOfOrNull { purchase ->
    val oldProductId = purchase.primaryProductId
    if (
        !purchase.isPending &&
        !oldProductId.isNullOrBlank() &&
        purchase.token.isNotBlank() &&
        purchase.belongsToUser(obfuscatedUserId)
    ) {
        BillingReplacement(
            oldProductId = oldProductId,
            oldPurchaseToken = purchase.token,
        )
    } else {
        null
    }
}
