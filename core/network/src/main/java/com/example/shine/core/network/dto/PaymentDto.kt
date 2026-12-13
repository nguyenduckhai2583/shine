package com.example.shine.core.network.dto

import com.example.shine.core.model.PaymentEntitlement
import kotlinx.serialization.Serializable

@Serializable
data class ProductIdsResponseDto(
    val productIds: List<String> = emptyList(),
)

@Serializable
data class VerifyPurchaseRequestDto(
    val purchaseToken: String,
    val productId: String,
)

@Serializable
data class VerifyPurchaseResponseDto(
    val verified: Boolean,
    val ownedProductIds: List<String> = emptyList(),
    val balance: Int = 0,
)

@Serializable
data class EntitlementResponseDto(
    val ownedProductIds: List<String> = emptyList(),
    val balance: Int = 0,
)

fun VerifyPurchaseResponseDto.toDomain() = PaymentEntitlement(
    ownedProductIds = ownedProductIds.toSet(),
    balance = balance,
)

fun EntitlementResponseDto.toDomain() = PaymentEntitlement(
    ownedProductIds = ownedProductIds.toSet(),
    balance = balance,
)
