package com.example.shine.core.payment.mapper

import com.android.billingclient.api.Purchase
import com.example.shine.core.payment.model.ProductPurchase

internal fun Purchase.toProductPurchaseOrNull(): ProductPurchase? {
    val isPending = when (purchaseState) {
        Purchase.PurchaseState.PURCHASED -> false
        Purchase.PurchaseState.PENDING -> true
        else -> return null
    }
    return ProductPurchase(
        token = purchaseToken,
        productIds = products,
        isAcknowledged = isAcknowledged,
        isPending = isPending,
        obfuscatedAccountId = accountIdentifiers?.obfuscatedAccountId,
    )
}
