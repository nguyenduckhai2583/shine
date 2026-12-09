package com.example.shine.core.network

import com.example.shine.core.network.dto.DeleteFcmTokenRequestDto
import com.example.shine.core.network.dto.RegisterFcmTokenRequestDto
import retrofit2.http.Body
import retrofit2.http.HTTP
import retrofit2.http.POST

interface NotificationApi {
    @POST("notification-services/fcm-tokens")
    suspend fun registerFcmToken(@Body request: RegisterFcmTokenRequestDto)

    @HTTP(method = "DELETE", path = "notification-services/fcm-tokens", hasBody = true)
    suspend fun deleteFcmToken(@Body request: DeleteFcmTokenRequestDto)
}
