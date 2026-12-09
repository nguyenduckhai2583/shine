package com.example.shine.core.common.notification

interface FcmTokenProvider {
    suspend fun getToken(): String?
}
