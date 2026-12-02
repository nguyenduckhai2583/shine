package com.example.shine.core.payment.engine

import com.example.shine.core.model.PaymentType
import com.example.shine.core.model.PlayPurchase
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class NonConsumablePurchaseEngine @Inject constructor(
    client: PlayBillingClient,
) : OneTimePurchaseEngine(client) {

    override val type: PaymentType = PaymentType.NON_CONSUMABLE

    override fun needsFinalization(purchase: PlayPurchase): Boolean =
        !purchase.isPending && !purchase.isAcknowledged

    override suspend fun finalizePurchase(purchase: PlayPurchase): Result<Unit> =
        if (purchase.isAcknowledged) Result.success(Unit) else client.acknowledge(purchase.token)
}
