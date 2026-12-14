package com.example.shine.core.fcm

interface FcmClient {
    suspend fun getToken(): String?
}
