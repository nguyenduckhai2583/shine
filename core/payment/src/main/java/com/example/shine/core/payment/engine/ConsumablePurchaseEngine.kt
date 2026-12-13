package com.example.shine.core.payment.engine

import com.example.shine.core.payment.model.ProductPurchase
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class ConsumablePurchaseEngine @Inject constructor(
    client: PlayBillingClient,
) : OneTimePurchaseEngine(client) {

    override fun needsFinalization(purchase: ProductPurchase): Boolean = !purchase.isPending

    override suspend fun finalizePurchase(purchase: ProductPurchase): Result<Unit> =
        client.consume(purchase.token)
}
