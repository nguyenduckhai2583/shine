package com.example.shine.core.fcm

interface FcmTokenProvider {
    suspend fun getToken(): String?
}
