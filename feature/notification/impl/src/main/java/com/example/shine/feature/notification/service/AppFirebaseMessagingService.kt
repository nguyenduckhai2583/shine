package com.example.shine.feature.notification.service

import com.example.shine.core.data.sync.FcmTokenSyncScheduler
import com.example.shine.feature.notification.NotificationHelper
import com.example.shine.feature.notification.NotificationIntentResolver
import com.example.shine.feature.notification.parser.FcmMessageParser
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class AppFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var fcmTokenSyncScheduler: FcmTokenSyncScheduler

    @Inject
    internal lateinit var intentResolver: NotificationIntentResolver

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        fcmTokenSyncScheduler.scheduleTokenSync(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val payload = FcmMessageParser.parse(
            rawData = message.data,
            title = message.notification?.title,
            description = message.notification?.body,
        ) ?: return

        val contentIntent = intentResolver.createContentIntent(payload.data)
        notificationHelper.showNotification(
            title = payload.title,
            body = payload.description,
            messageId = payload.data.messageId,
            contentIntent = contentIntent,
        )
    }
}
