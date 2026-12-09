package com.example.shine.core.data.repository

import com.example.shine.core.common.notification.FcmTokenProvider
import com.example.shine.core.network.NotificationApi
import com.example.shine.core.network.dto.DeleteFcmTokenRequestDto
import com.example.shine.core.network.dto.RegisterFcmTokenRequestDto
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationRepositoryImplTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private class FakeNotificationApi : NotificationApi {
        val registeredRequests = mutableListOf<RegisterFcmTokenRequestDto>()
        val deletedRequests = mutableListOf<DeleteFcmTokenRequestDto>()
        var failNext = false

        override suspend fun registerFcmToken(request: RegisterFcmTokenRequestDto) {
            if (failNext) error("Network error")
            registeredRequests += request
        }

        override suspend fun deleteFcmToken(request: DeleteFcmTokenRequestDto) {
            if (failNext) error("Network error")
            deletedRequests += request
        }
    }

    private class FakeFcmTokenProvider(var token: String? = "fcm_token_1") : FcmTokenProvider {
        override suspend fun getToken(): String? = token
    }

    @Test
    fun registerFcmToken_registersProviderToken_whenTokenArgumentIsNull() = runTest {
        val api = FakeNotificationApi()
        val repository = NotificationRepositoryImpl(
            notificationApi = api,
            fcmTokenProvider = FakeFcmTokenProvider("  fcm_abc  "),
            ioDispatcher = testDispatcher,
        )

        val result = repository.registerFcmToken()

        assertTrue(result.isSuccess)
        assertEquals(
            listOf(RegisterFcmTokenRequestDto(token = "fcm_abc", os = "ANDROID", tokenType = "FCM")),
            api.registeredRequests,
        )
    }

    @Test
    fun registerFcmToken_registersExplicitToken_whenTokenProvided() = runTest {
        val api = FakeNotificationApi()
        val repository = NotificationRepositoryImpl(
            notificationApi = api,
            fcmTokenProvider = FakeFcmTokenProvider("ignored_token"),
            ioDispatcher = testDispatcher,
        )

        val result = repository.registerFcmToken("  new_token  ")

        assertTrue(result.isSuccess)
        assertEquals(
            listOf(RegisterFcmTokenRequestDto(token = "new_token", os = "ANDROID", tokenType = "FCM")),
            api.registeredRequests,
        )
    }

    @Test
    fun registerFcmToken_skipsApiCall_whenTokenIsNullOrBlank() = runTest {
        val api = FakeNotificationApi()
        val repository = NotificationRepositoryImpl(
            notificationApi = api,
            fcmTokenProvider = FakeFcmTokenProvider("   "),
            ioDispatcher = testDispatcher,
        )

        val result = repository.registerFcmToken()

        assertTrue(result.isSuccess)
        assertTrue(api.registeredRequests.isEmpty())
    }

    @Test
    fun deleteCurrentFcmToken_callsDeleteEndpointWithToken() = runTest {
        val api = FakeNotificationApi()
        val repository = NotificationRepositoryImpl(
            notificationApi = api,
            fcmTokenProvider = FakeFcmTokenProvider("fcm_abc"),
            ioDispatcher = testDispatcher,
        )

        val result = repository.deleteCurrentFcmToken()

        assertTrue(result.isSuccess)
        assertEquals(listOf(DeleteFcmTokenRequestDto(token = "fcm_abc")), api.deletedRequests)
    }

    @Test
    fun registerFcmToken_returnsFailure_whenApiThrows() = runTest {
        val api = FakeNotificationApi().apply { failNext = true }
        val repository = NotificationRepositoryImpl(
            notificationApi = api,
            fcmTokenProvider = FakeFcmTokenProvider(),
            ioDispatcher = testDispatcher,
        )

        val result = repository.registerFcmToken("fcm_abc")

        assertTrue(result.isFailure)
    }
}
