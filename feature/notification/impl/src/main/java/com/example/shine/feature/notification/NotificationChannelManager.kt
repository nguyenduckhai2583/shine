package com.example.shine.feature.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationChannelManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val notificationManager: NotificationManager
        get() = context.getSystemService(NotificationManager::class.java)

    val defaultChannelId: String
        get() = context.getString(R.string.default_notification_channel_id)

    fun ensureChannels() {
        val generalChannel = NotificationChannel(
            defaultChannelId,
            context.getString(R.string.notification_channel_general_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notification_channel_general_description)
        }

        notificationManager.createNotificationChannel(generalChannel)
    }
}
