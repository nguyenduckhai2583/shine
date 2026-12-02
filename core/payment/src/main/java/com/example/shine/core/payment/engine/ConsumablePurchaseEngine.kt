package com.example.shine.core.payment.engine

import com.example.shine.core.model.PaymentType
import com.example.shine.core.model.PlayPurchase
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class ConsumablePurchaseEngine @Inject constructor(
    client: PlayBillingClient,
) : OneTimePurchaseEngine(client) {

    override val type: PaymentType = PaymentType.CONSUMABLE

    override fun needsFinalization(purchase: PlayPurchase): Boolean = !purchase.isPending

    override suspend fun finalizePurchase(purchase: PlayPurchase): Result<Unit> =
        client.consume(purchase.token)
}
