package com.example.shine.core.payment.engine

import com.example.shine.core.payment.model.ProductPurchase
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class NonConsumablePurchaseEngine @Inject constructor(
    client: PlayBillingClient,
) : OneTimePurchaseEngine(client) {

    override fun needsFinalization(purchase: ProductPurchase): Boolean =
        !purchase.isPending && !purchase.isAcknowledged

    override suspend fun finalizePurchase(purchase: ProductPurchase): Result<Unit> =
        if (purchase.isAcknowledged) Result.success(Unit) else client.acknowledge(purchase.token)
}
