package com.example.shine.core.payment.model

sealed interface ProductInfo {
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
        val offerToken: String? = null,
    ) : ProductInfo {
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
        val billingPeriod: String,
        val freeTrialPeriod: String? = null,
    ) : ProductInfo {
        override val id: String get() = "$productId:$basePlanId"
    }
}
