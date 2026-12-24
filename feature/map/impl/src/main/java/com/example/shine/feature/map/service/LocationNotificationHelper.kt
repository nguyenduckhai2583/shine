package com.example.shine.feature.map.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.shine.core.model.LocationData
import com.example.shine.feature.map.R
import com.example.shine.feature.map.api.MapDeepLinks
import com.example.shine.feature.map.utils.LocationServiceConstants
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class LocationNotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val notificationManager: NotificationManager
        get() = context.getSystemService(NotificationManager::class.java)

    fun ensureNotificationChannel() {
        val existing = notificationManager.getNotificationChannel(LocationServiceConstants.NOTIFICATION_CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            LocationServiceConstants.NOTIFICATION_CHANNEL_ID,
            context.getString(R.string.location_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.location_notification_channel_description)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    fun buildTrackingNotification(
        location: LocationData? = null,
        startedAtMillis: Long = System.currentTimeMillis(),
    ): Notification {
        ensureNotificationChannel()

        val title = context.getString(R.string.location_notification_title)
        val bigTextStyle = NotificationCompat.BigTextStyle()
            .setBigContentTitle(title)
            .setSummaryText(context.getString(R.string.location_notification_summary))
            .bigText(buildBigText(location))

        val contentPendingIntent = buildShowMapIntent()?.let { intent ->
            PendingIntent.getActivity(
                context,
                REQUEST_CODE_CONTENT,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val stopPendingIntent = createServicePendingIntent(
            requestCode = REQUEST_CODE_STOP,
            action = LocationServiceConstants.ACTION_STOP_TRACKING,
        )
        val dismissPendingIntent = createServicePendingIntent(
            requestCode = REQUEST_CODE_DISMISS,
            action = LocationServiceConstants.ACTION_NOTIFICATION_DISMISSED,
        )

        return NotificationCompat.Builder(context, LocationServiceConstants.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_location_notification)
            .setContentTitle(title)
            .setContentText(buildShortContentText(location))
            .setStyle(bigTextStyle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setWhen(startedAtMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setRequestPromotedOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setDeleteIntent(dismissPendingIntent)
            .addAction(
                0,
                context.getString(R.string.location_notification_stop_action),
                stopPendingIntent,
            )
            .apply {
                contentPendingIntent?.let(::setContentIntent)
            }
            .build()
    }

    fun notifyTrackingNotification(location: LocationData?, startedAtMillis: Long) {
        val notification = buildTrackingNotification(
            location = location,
            startedAtMillis = startedAtMillis,
        )
        runCatching {
            notificationManager.notify(LocationServiceConstants.TRACKING_NOTIFICATION_ID, notification)
        }
    }

    private fun buildShowMapIntent(): Intent? {
        val actionIntent = Intent(MapDeepLinks.ACTION_SHOW_MAP).apply {
            setPackage(context.packageName)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        if (context.packageManager.resolveActivity(actionIntent, 0) != null) {
            return actionIntent
        }
        return context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
    }

    private fun createServicePendingIntent(requestCode: Int, action: String): PendingIntent = PendingIntent.getService(
        context,
        requestCode,
        Intent(context, LocationService::class.java).apply {
            this.action = action
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun buildShortContentText(location: LocationData?): String = location?.let { (latitude, longitude) ->
        context.getString(R.string.map_coordinates_format, latitude, longitude)
    } ?: context.getString(R.string.location_notification_locating)

    private fun buildBigText(location: LocationData?): String {
        if (location == null) {
            return context.getString(R.string.location_notification_locating)
        }

        val coordinatesLine = context.getString(
            R.string.location_notification_coordinates_line,
            location.latitude,
            location.longitude,
        )
        val accuracyLine = location.accuracyMeters?.let { accuracy ->
            context.getString(R.string.location_notification_accuracy_line, accuracy.roundToInt())
        }
        return listOfNotNull(coordinatesLine, accuracyLine).joinToString(separator = "\n")
    }

    private companion object {
        const val REQUEST_CODE_CONTENT = 0
        const val REQUEST_CODE_STOP = 1
        const val REQUEST_CODE_DISMISS = 2
    }
}
