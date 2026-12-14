package com.example.shine.core.payment.model

internal enum class BillingProductType {
    INAPP,
    SUBS,
}

internal data class BillingReplacement(
    val oldProductId: String,
    val oldPurchaseToken: String,
)

internal sealed interface BillingRequest {
    val productType: BillingProductType
    val productId: String
    val obfuscatedUserId: String

    data class OneTime(
        override val productId: String,
        override val obfuscatedUserId: String,
    ) : BillingRequest {
        override val productType: BillingProductType = BillingProductType.INAPP
    }

    data class Subscription(
        override val productId: String,
        override val obfuscatedUserId: String,
        val basePlanId: String?,
        val replacement: BillingReplacement? = null,
    ) : BillingRequest {
        override val productType: BillingProductType = BillingProductType.SUBS
    }
}
