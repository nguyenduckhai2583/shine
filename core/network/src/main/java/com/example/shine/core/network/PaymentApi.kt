package com.example.shine.core.network

import com.example.shine.core.network.dto.EntitlementResponseDto
import com.example.shine.core.network.dto.ProductIdsResponseDto
import com.example.shine.core.network.dto.VerifyPurchaseRequestDto
import com.example.shine.core.network.dto.VerifyPurchaseResponseDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface PaymentApi {
    @GET("billing/products")
    suspend fun getProductIds(): ProductIdsResponseDto

    @POST("billing/purchases/verify")
    suspend fun verifyPurchase(@Body request: VerifyPurchaseRequestDto): VerifyPurchaseResponseDto

    @GET("billing/entitlement")
    suspend fun getEntitlement(): EntitlementResponseDto
}
