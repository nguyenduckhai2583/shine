package com.example.shine.core.fcm

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class DefaultFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var fcmEventHandler: FcmEventHandler

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        fcmEventHandler.onNewToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val payload = FcmMessageParser.parse(
            rawData = message.data,
            title = message.notification?.title,
            description = message.notification?.body,
        ) ?: return

        fcmEventHandler.onNotificationReceived(payload)
    }
}
