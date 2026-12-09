package com.example.shine.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class RegisterFcmTokenRequestDto(
    val token: String,
    val os: String = OS_ANDROID,
    val tokenType: String = TOKEN_TYPE_FCM,
) {
    companion object {
        const val OS_ANDROID = "ANDROID"
        const val TOKEN_TYPE_FCM = "FCM"
    }
}

@Serializable
data class DeleteFcmTokenRequestDto(
    val token: String,
)
