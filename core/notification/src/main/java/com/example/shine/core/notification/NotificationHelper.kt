package com.example.shine.core.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.shine.feature.home.api.HomeIntent
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val channelManager: NotificationChannelManager,
) {
    private val notificationIdGenerator = AtomicInteger(INITIAL_NOTIFICATION_ID)

    @SuppressLint("MissingPermission")
    fun showNotification(remoteMessage: RemoteMessage) {
        if (!canPostNotifications()) return

        val notification = remoteMessage.notification ?: return
        val title = notification.title?.takeIf { it.isNotBlank() }
            ?: context.applicationInfo.loadLabel(context.packageManager).toString()
                .ifBlank { context.getString(R.string.notification_default_title) }
        val body = notification.body?.takeIf { it.isNotBlank() } ?: return

        channelManager.ensureChannels()
        val channelId = context.getString(R.string.default_notification_channel_id)
        val notificationId = remoteMessage.messageId?.hashCode()
            ?: notificationIdGenerator.getAndIncrement()

        val launchIntent = HomeIntent.create(
            context = context,
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
        )
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentIntent)

        NotificationManagerCompat.from(context).notify(
            notification.tag,
            notificationId,
            builder.build(),
        )
    }

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private companion object {
        const val INITIAL_NOTIFICATION_ID = 10_000
    }
}
