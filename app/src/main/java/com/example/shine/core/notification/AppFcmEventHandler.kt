package com.example.shine.core.notification

import com.example.shine.core.data.sync.FcmTokenSyncScheduler
import com.example.shine.core.fcm.FcmEventHandler
import com.example.shine.core.fcm.FcmNotificationPayload
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppFcmEventHandler @Inject constructor(
    private val notificationHelper: NotificationHelper,
    private val fcmTokenSyncScheduler: FcmTokenSyncScheduler,
    private val intentFactory: PushNotificationIntentFactory,
) : FcmEventHandler {

    override fun onNewToken(token: String) {
        fcmTokenSyncScheduler.scheduleTokenSync(token)
    }

    override fun onNotificationReceived(payload: FcmNotificationPayload) {
        val contentIntent = intentFactory.createContentIntent(payload.data)
        notificationHelper.showNotification(
            title = payload.title,
            body = payload.description,
            messageId = payload.data.messageId,
            contentIntent = contentIntent,
        )
    }
}
