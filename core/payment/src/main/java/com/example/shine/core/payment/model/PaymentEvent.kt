package com.example.shine.core.payment.model

sealed interface PaymentEvent {
    data class Purchased(val purchase: ProductPurchase) : PaymentEvent
    data class Pending(val productId: String) : PaymentEvent
    data object UserCancelled : PaymentEvent
    data object AlreadyOwned : PaymentEvent
    data class Failed(val error: BillingError) : PaymentEvent
}
