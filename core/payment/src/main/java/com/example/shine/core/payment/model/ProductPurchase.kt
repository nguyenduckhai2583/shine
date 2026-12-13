package com.example.shine.core.payment.model

data class ProductPurchase(
    val token: String,
    val productIds: List<String>,
    val isAcknowledged: Boolean,
    val isPending: Boolean = false,
    val obfuscatedAccountId: String? = null,
) {
    val primaryProductId: String?
        get() = productIds.firstOrNull()

    fun belongsToUser(userId: String): Boolean = obfuscatedAccountId == userId
}
