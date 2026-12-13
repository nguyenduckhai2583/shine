package com.example.shine.core.network

import com.example.shine.core.model.PaymentEntitlement
import com.example.shine.core.network.dto.VerifyPurchaseRequestDto
import com.example.shine.core.network.dto.toDomain
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class PaymentApiTest {

    private val server = MockWebServer()
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }
    private lateinit var api: PaymentApi

    @Before
    fun setUp() {
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(PaymentApi::class.java)
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `getEntitlement and verifyPurchase serialize and deserialize billing DTOs accurately`() = runTest {
        server.enqueue(MockResponse(code = 200, body = """{"ownedProductIds":["shine_pro"],"balance":150}"""))
        server.enqueue(MockResponse(code = 200, body = """{"verified":true,"ownedProductIds":["shine_pro"],"balance":250}"""))

        val entitlement = api.getEntitlement()
        assertEquals(PaymentEntitlement(ownedProductIds = setOf("shine_pro"), balance = 150), entitlement.toDomain())
        assertEquals("/billing/entitlement", server.takeRequest().url.encodedPath)

        val verify = api.verifyPurchase(
            VerifyPurchaseRequestDto(
                purchaseToken = "tok_123",
                productId = "pack_100",
            ),
        )
        assertTrue(verify.verified)
        assertEquals(PaymentEntitlement(ownedProductIds = setOf("shine_pro"), balance = 250), verify.toDomain())

        val verifyReq = server.takeRequest()
        assertEquals("/billing/purchases/verify", verifyReq.url.encodedPath)
        assertTrue(verifyReq.body?.utf8()?.contains(""""purchaseToken":"tok_123"""") == true)
    }
}
