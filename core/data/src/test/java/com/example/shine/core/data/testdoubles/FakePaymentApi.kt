package com.example.shine.core.data.testdoubles

import com.example.shine.core.network.PaymentApi
import com.example.shine.core.network.dto.EntitlementResponseDto
import com.example.shine.core.network.dto.ProductIdsResponseDto
import com.example.shine.core.network.dto.VerifyPurchaseRequestDto
import com.example.shine.core.network.dto.VerifyPurchaseResponseDto

class FakePaymentApi : PaymentApi {
    var productIdsResponse: ProductIdsResponseDto = ProductIdsResponseDto(emptyList())
    var entitlementResponse: EntitlementResponseDto = EntitlementResponseDto()
    var verifyPurchaseResponse: VerifyPurchaseResponseDto = VerifyPurchaseResponseDto(verified = true)
    var failure: Throwable? = null

    val verifyRequests = mutableListOf<VerifyPurchaseRequestDto>()
    var entitlementCalls: Int = 0
        private set

    override suspend fun getProductIds(): ProductIdsResponseDto {
        failure?.let { throw it }
        return productIdsResponse
    }

    override suspend fun verifyPurchase(request: VerifyPurchaseRequestDto): VerifyPurchaseResponseDto {
        failure?.let { throw it }
        verifyRequests += request
        return verifyPurchaseResponse
    }

    override suspend fun getEntitlement(): EntitlementResponseDto {
        failure?.let { throw it }
        entitlementCalls += 1
        return entitlementResponse
    }
}
