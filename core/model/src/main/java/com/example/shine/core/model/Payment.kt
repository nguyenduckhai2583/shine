package com.example.shine.core.model

enum class PaymentType {
    CONSUMABLE,
    NON_CONSUMABLE,
    SUBSCRIPTION,
}

sealed interface PaymentProduct {
    val id: String
    val productId: String
    val title: String
    val description: String
    val formattedPrice: String
    val priceAmountMicros: Long
    val currencyCode: String

    data class OneTime(
        override val productId: String,
        override val title: String,
        override val description: String,
        override val formattedPrice: String,
        override val priceAmountMicros: Long,
        override val currencyCode: String,
        val offerToken: String? = null,
    ) : PaymentProduct {
        override val id: String get() = productId
    }

    data class Subscription(
        override val productId: String,
        val basePlanId: String,
        val offerId: String?,
        val offerToken: String,
        override val title: String,
        override val description: String,
        override val formattedPrice: String,
        override val priceAmountMicros: Long,
        override val currencyCode: String,
        val billingPeriod: String,
        val freeTrialPeriod: String? = null,
    ) : PaymentProduct {
        override val id: String get() = "$productId:$basePlanId"
    }
}

data class PlayPurchase(
    val token: String,
    val productIds: List<String>,
    val isAcknowledged: Boolean,
    val isPending: Boolean = false,
    val obfuscatedAccountId: String? = null,
) {
    val primaryProductId: String?
        get() = productIds.firstOrNull()

    fun belongsToUser(userId: String): Boolean =
        obfuscatedAccountId == null || obfuscatedAccountId == userId
}

sealed interface BillingUpdate {
    data class Purchased(val purchase: PlayPurchase) : BillingUpdate
    data class Pending(val productId: String) : BillingUpdate
    data object UserCancelled : BillingUpdate
    data object AlreadyOwned : BillingUpdate
    data class Failed(val error: PaymentError) : BillingUpdate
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

class PaymentException(
    val error: PaymentError,
) : Exception(error::class.simpleName)

sealed interface PurchaseStatus {
    data object Idle : PurchaseStatus
    data class Pending(val productId: String) : PurchaseStatus
    data class Verifying(val productId: String) : PurchaseStatus
    data class Succeeded(val productId: String) : PurchaseStatus
    data class Failed(val error: PaymentError) : PurchaseStatus
}
