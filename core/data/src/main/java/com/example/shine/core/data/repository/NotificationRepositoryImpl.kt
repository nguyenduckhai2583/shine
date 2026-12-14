package com.example.shine.core.data.repository

import com.example.shine.core.common.di.IoDispatcher
import com.example.shine.core.common.util.suspendRunCatching
import com.example.shine.core.fcm.FcmClient
import com.example.shine.core.network.NotificationApi
import com.example.shine.core.network.dto.DeleteFcmTokenRequestDto
import com.example.shine.core.network.dto.RegisterFcmTokenRequestDto
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepositoryImpl @Inject constructor(
    private val notificationApi: NotificationApi,
    private val fcmClient: FcmClient,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : NotificationRepository {

    override suspend fun registerFcmToken(token: String?): Result<Unit> = suspendRunCatching {
        val resolvedToken = (token ?: fcmClient.getToken())?.trim().orEmpty()
        if (resolvedToken.isEmpty()) return@suspendRunCatching
        withContext(ioDispatcher) {
            notificationApi.registerFcmToken(RegisterFcmTokenRequestDto(token = resolvedToken))
        }
    }

    override suspend fun deleteCurrentFcmToken(): Result<Unit> = suspendRunCatching {
        val token = fcmClient.getToken()?.trim().orEmpty()
        if (token.isEmpty()) return@suspendRunCatching
        withContext(ioDispatcher) {
            notificationApi.deleteFcmToken(DeleteFcmTokenRequestDto(token = token))
        }
    }
}
