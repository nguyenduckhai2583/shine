package com.example.shine.feature.alarm.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import com.example.shine.core.common.util.TimeFormatter
import com.example.shine.core.model.Alarm
import com.example.shine.feature.alarm.R
import com.example.shine.feature.alarm.receiver.AlarmReceiver
import com.example.shine.feature.alarm.ringing.AlarmRingingActivity
import com.example.shine.feature.alarm.utils.AlarmServiceConstants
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
        val existing =
            notificationManager.getNotificationChannel(AlarmServiceConstants.NOTIFICATION_CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            AlarmServiceConstants.NOTIFICATION_CHANNEL_ID,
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

    /**
     * Notification used to call `startForeground()` right away, before the alarm has been
     * loaded from the database. It only needs the id: the full-screen activity loads the
     * alarm details by itself. This is the only notification carrying the full-screen intent.
     */
    fun buildInitialRingingNotification(alarmId: String): Notification = baseRingingNotification(alarmId)
        .setContentTitle(context.getString(R.string.alarm_notification_default_label))
        .setContentText(context.getString(R.string.alarm_notification_ringing_subtitle))
        .setFullScreenIntent(activityPendingIntent(alarmId), true)
        .build()

    /** Replaces the initial notification with the alarm's label and time. */
    fun updateRingingNotification(alarm: Alarm) {
        val formattedTime = TimeFormatter.formatClockTime(alarm.hour, alarm.minute)
        val notification = baseRingingNotification(alarm.id)
            .setContentTitle(alarm.label.ifBlank { context.getString(R.string.alarm_notification_default_label) })
            .setContentText(formattedTime)
            .build()
        notificationManager.notify(AlarmServiceConstants.RINGING_NOTIFICATION_ID, notification)
    }

    private fun baseRingingNotification(alarmId: String): NotificationCompat.Builder {
        ensureNotificationChannel()

        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            AlarmReceiver.stopIntent(context, alarmId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            2,
            AlarmReceiver.snoozeIntent(context, alarmId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(context, AlarmServiceConstants.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm_notification)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setContentIntent(activityPendingIntent(alarmId))
            .addAction(
                0,
                context.getString(R.string.alarm_notification_action_snooze),
                snoozePendingIntent,
            )
            .addAction(
                0,
                context.getString(R.string.alarm_notification_action_dismiss),
                dismissPendingIntent,
            )
    }

    private fun activityPendingIntent(alarmId: String): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        AlarmRingingActivity.createIntent(context, alarmId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun cancelRingingNotification() {
        notificationManager.cancel(AlarmServiceConstants.RINGING_NOTIFICATION_ID)
    }
}
