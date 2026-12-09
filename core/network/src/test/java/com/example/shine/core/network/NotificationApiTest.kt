package com.example.shine.core.network

import com.example.shine.core.network.dto.DeleteFcmTokenRequestDto
import com.example.shine.core.network.dto.RegisterFcmTokenRequestDto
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

class NotificationApiTest {

    private val server = MockWebServer()
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }
    private lateinit var api: NotificationApi

    @Before
    fun setUp() {
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .addCallAdapterFactory(ErrorMappingCallAdapterFactory(json))
            .build()
            .create(NotificationApi::class.java)
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `registerFcmToken sends POST notification-services fcm-tokens with token os and tokenType`() = runTest {
        server.enqueue(MockResponse(code = 200, body = "{}"))

        api.registerFcmToken(RegisterFcmTokenRequestDto(token = "fcm_tok_123"))

        val request = server.takeRequest()
        val body = request.body?.utf8().orEmpty()
        assertEquals("POST", request.method)
        assertEquals("/notification-services/fcm-tokens", request.url.encodedPath)
        assertTrue(body.contains("\"token\":\"fcm_tok_123\""))
        assertTrue(body.contains("\"os\":\"ANDROID\""))
        assertTrue(body.contains("\"tokenType\":\"FCM\""))
    }

    @Test
    fun `deleteFcmToken sends DELETE notification-services fcm-tokens with token body`() = runTest {
        server.enqueue(MockResponse(code = 204))

        api.deleteFcmToken(DeleteFcmTokenRequestDto(token = "fcm_tok_123"))

        val request = server.takeRequest()
        val body = request.body?.utf8().orEmpty()
        assertEquals("DELETE", request.method)
        assertEquals("/notification-services/fcm-tokens", request.url.encodedPath)
        assertTrue(body.contains("\"token\":\"fcm_tok_123\""))
    }
}
