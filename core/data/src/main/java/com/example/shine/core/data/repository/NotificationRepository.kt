package com.example.shine.core.data.repository

interface NotificationRepository {
    suspend fun registerFcmToken(token: String? = null): Result<Unit>

    suspend fun deleteCurrentFcmToken(): Result<Unit>
}
