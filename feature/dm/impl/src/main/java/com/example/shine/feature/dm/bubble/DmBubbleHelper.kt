package com.example.shine.feature.dm.bubble

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.content.LocusIdCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.shine.core.common.permission.canShowNotificationBubbles
import com.example.shine.core.common.permission.isBubblesSupported
import com.example.shine.core.common.permission.isNotificationBubblesEnabled
import com.example.shine.core.common.util.NotificationConstants
import com.example.shine.core.model.DirectMessage
import com.example.shine.feature.dm.R
import com.example.shine.feature.dm.api.DmIntent
import com.example.shine.feature.shortcut.api.PublishedConversationShortcut

internal object DmBubbleHelper {

    internal const val BUBBLE_DESIRED_HEIGHT_DP = 600

    @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.Q)
    fun isSupported(): Boolean = isBubblesSupported()

    fun canShowBubble(context: Context): Boolean = context.canShowNotificationBubbles()

    fun isBubblesEnabled(context: Context): Boolean = context.isNotificationBubblesEnabled()

    @SuppressLint("MissingPermission")
    fun showBubble(
        context: Context,
        directMessage: DirectMessage,
        shortcut: PublishedConversationShortcut,
        deepLinkHost: String,
        messageId: String? = null,
    ): Boolean {
        if (!canShowBubble(context)) return false

        ensureDefaultChannel(context)

        val notificationId = shortcut.id.hashCode()
        val bubbleIcon = shortcut.icon ?: IconCompat.createWithResource(context, R.drawable.ic_dm_bubble)
        val bubblePendingIntent = createBubblePendingIntent(
            context = context,
            notificationId = notificationId,
            dmId = directMessage.id,
            messageId = messageId,
        )
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            DmIntent.create(
                context = context,
                host = deepLinkHost,
                dmId = directMessage.id,
                messageId = messageId,
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val messagingStyle = createMessagingStyle(
            context = context,
            displayName = directMessage.name.ifBlank { "?" },
            shortcutId = shortcut.id,
            bubbleIcon = bubbleIcon,
        )
        val bubbleMetadata = NotificationCompat.BubbleMetadata.Builder(bubblePendingIntent, bubbleIcon)
            .setDesiredHeight(BUBBLE_DESIRED_HEIGHT_DP)
            .setAutoExpandBubble(true)
            .setSuppressNotification(true)
            .build()

        val notification = NotificationCompat.Builder(context, NotificationConstants.DEFAULT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_dm_bubble)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setShortcutId(shortcut.id)
            .setLocusId(LocusIdCompat(shortcut.id))
            .setContentIntent(contentPendingIntent)
            .setStyle(messagingStyle)
            .setBubbleMetadata(bubbleMetadata)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
        return true
    }

    private fun createBubblePendingIntent(
        context: Context,
        notificationId: Int,
        dmId: String,
        messageId: String?,
    ): PendingIntent {
        val bubbleIntent = DmBubbleActivity.createIntent(
            context = context,
            dmId = dmId,
            messageId = messageId,
        )
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getActivity(context, notificationId, bubbleIntent, flags)
    }

    private fun createMessagingStyle(
        context: Context,
        displayName: String,
        shortcutId: String,
        bubbleIcon: IconCompat,
    ): NotificationCompat.MessagingStyle {
        val selfPerson = Person.Builder()
            .setName(context.getString(R.string.dm_bubble_self_name))
            .setKey("shine_self")
            .build()
        val senderPerson = Person.Builder()
            .setName(displayName)
            .setKey(shortcutId)
            .setIcon(bubbleIcon)
            .setImportant(true)
            .build()
        return NotificationCompat.MessagingStyle(selfPerson).addMessage(
            context.getString(R.string.dm_bubble_opened_message),
            System.currentTimeMillis(),
            senderPerson,
        )
    }

    private fun ensureDefaultChannel(context: Context) {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        if (notificationManager.getNotificationChannel(NotificationConstants.DEFAULT_CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            NotificationConstants.DEFAULT_CHANNEL_ID,
            context.getString(R.string.dm_bubble_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                setAllowBubbles(true)
            }
        }
        notificationManager.createNotificationChannel(channel)
    }
}
