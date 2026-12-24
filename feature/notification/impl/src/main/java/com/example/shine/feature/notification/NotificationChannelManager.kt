package com.example.shine.feature.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.shine.core.common.util.NotificationConstants
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationChannelManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val notificationManager: NotificationManager
        get() = context.getSystemService(NotificationManager::class.java)

    val defaultChannelId: String = NotificationConstants.DEFAULT_CHANNEL_ID

    fun ensureChannels() {
        val generalChannel = NotificationChannel(
            defaultChannelId,
            context.getString(R.string.notification_channel_general_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notification_channel_general_description)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                setAllowBubbles(true)
            }
        }

        notificationManager.createNotificationChannel(generalChannel)
    }
}
