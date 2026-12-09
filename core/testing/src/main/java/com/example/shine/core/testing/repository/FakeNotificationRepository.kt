package com.example.shine.core.testing.repository

import com.example.shine.core.data.repository.NotificationRepository

class FakeNotificationRepository : NotificationRepository {
    val registeredTokens = mutableListOf<String?>()
    var deleteCurrentTokenCallCount = 0
        private set

    override suspend fun registerFcmToken(token: String?): Result<Unit> {
        registeredTokens += token
        return Result.success(Unit)
    }

    override suspend fun deleteCurrentFcmToken(): Result<Unit> {
        deleteCurrentTokenCallCount++
        return Result.success(Unit)
    }
}
