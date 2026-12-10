package com.example.shine.core.fcm

interface FcmEventHandler {
    fun onNewToken(token: String)

    fun onNotificationReceived(payload: FcmNotificationPayload)
}
