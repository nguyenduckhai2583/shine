package com.example.shine.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import com.example.shine.R
import com.example.shine.core.designsystem.util.TimeFormatter
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmNotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val notificationManager: NotificationManager
        get() = context.getSystemService(NotificationManager::class.java)

    fun ensureNotificationChannel() {
        val existing = notificationManager.getNotificationChannel(AlarmConstants.NOTIFICATION_CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            AlarmConstants.NOTIFICATION_CHANNEL_ID,
            context.getString(R.string.alarm_notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.alarm_notification_channel_description)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }
        notificationManager.createNotificationChannel(channel)
    }

    fun buildRingingNotification(info: RingingAlarmInfo): Notification {
        ensureNotificationChannel()

        val displayTime = TimeFormatter.formatClockTime(info.hour, info.minute)
        val displayTitle = info.label.ifBlank { context.getString(R.string.alarm_default_label) }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            0,
            AlarmRingingActivity.createIntent(context, info),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            AlarmReceiver.stopIntent(context, info.alarmId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            2,
            AlarmReceiver.snoozeIntent(context, info.alarmId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(context, AlarmConstants.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setContentTitle(displayTitle)
            .setContentText(displayTime)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(0, context.getString(R.string.alarm_action_snooze), snoozePendingIntent)
            .addAction(0, context.getString(R.string.alarm_action_dismiss), dismissPendingIntent)
            .build()
    }

    fun cancelRingingNotification() {
        notificationManager.cancel(AlarmConstants.RINGING_NOTIFICATION_ID)
    }
}
