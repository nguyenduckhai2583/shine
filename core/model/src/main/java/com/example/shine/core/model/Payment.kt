package com.example.shine.core.model

sealed interface PaymentProduct {
    val id: String
    val productId: String
    val title: String
    val description: String
    val formattedPrice: String

    data class OneTime(
        override val productId: String,
        override val title: String,
        override val description: String,
        override val formattedPrice: String,
    ) : PaymentProduct {
        override val id: String get() = productId
    }

    data class Subscription(
        override val productId: String,
        val basePlanId: String,
        override val title: String,
        override val description: String,
        override val formattedPrice: String,
        val billingPeriod: String,
        val freeTrialPeriod: String? = null,
    ) : PaymentProduct {
        override val id: String get() = "$productId:$basePlanId"
    }
}

/**
 * Authoritative user entitlement state, populated exclusively from Backend responses.
 */
data class PaymentEntitlement(
    val ownedProductIds: Set<String> = emptySet(),
    val balance: Int = 0,
)

/**
 * User-actionable payment error categories aligned with Google Play Billing UX guidelines.
 * Low-level response codes and debug messages are logged internally and never exposed to UI.
 */
sealed interface PaymentError {
    data object BillingUnavailable : PaymentError
    data object ProductUnavailable : PaymentError
    data object TransactionFailed : PaymentError
}

sealed interface PaymentStatus {
    data object Idle : PaymentStatus
    data class Pending(val productId: String) : PaymentStatus
    data class Verifying(val productId: String) : PaymentStatus
    data class Succeeded(val productId: String) : PaymentStatus
    data class Failed(val error: PaymentError) : PaymentStatus
}
