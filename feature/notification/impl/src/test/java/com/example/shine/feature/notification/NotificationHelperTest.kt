package com.example.shine.feature.notification

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.core.net.toUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NotificationHelperTest {

    private lateinit var application: Application
    private lateinit var notificationManager: NotificationManager
    private lateinit var helper: NotificationHelper

    @Before
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        notificationManager = application.getSystemService(NotificationManager::class.java)
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(notificationManager).setNotificationsEnabled(true)
        helper = NotificationHelper(
            context = application,
            channelManager = NotificationChannelManager(application),
        )
    }

    @Test
    fun showNotification_whenPermissionDenied_doesNotPostNotification() {
        shadowOf(application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        helper.showNotification(
            title = "General",
            body = "Hello team",
            messageId = "msg-1",
        )

        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun showNotification_whenTitleOrBodyIsBlank_doesNotPostNotification() {
        helper.showNotification(
            title = "   ",
            body = "Hello team",
            messageId = "msg-1",
        )
        helper.showNotification(
            title = "General",
            body = "   ",
            messageId = "msg-2",
        )

        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun showNotification_withContentIntent_postsNotificationWithExpectedContent() {
        val targetIntent = Intent(Intent.ACTION_VIEW, "https://example.com/chat/channels/ch-1/msg-1".toUri())
            .setPackage(application.packageName)

        helper.showNotification(
            title = "#general",
            body = "New message",
            messageId = "msg-1",
            contentIntent = targetIntent,
        )

        val posted = shadowOf(notificationManager).getNotification("msg-1".hashCode())
        assertNotNull(posted)
        assertEquals("#general", posted.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("New message", posted.extras.getString(Notification.EXTRA_TEXT))
        val pendingIntentShadow = shadowOf(posted.contentIntent)
        assertEquals(targetIntent.data, pendingIntentShadow.savedIntent.data)
    }

    @Test
    fun showNotification_withoutContentIntent_fallsBackToLauncherIntent() {
        val launcherComponent = ComponentName(application.packageName, "${application.packageName}.MainActivity")
        val packageManagerShadow = shadowOf(application.packageManager)
        packageManagerShadow.addActivityIfNotPresent(launcherComponent)
        packageManagerShadow.addIntentFilterForActivity(
            launcherComponent,
            IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            },
        )

        helper.showNotification(
            title = "Announcement",
            body = "Announcement body",
            messageId = "msg-2",
        )

        val posted = shadowOf(notificationManager).allNotifications.single()
        assertEquals("Announcement", posted.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Announcement body", posted.extras.getString(Notification.EXTRA_TEXT))
        assertNotNull(posted.contentIntent)
        assertEquals(launcherComponent, shadowOf(posted.contentIntent).savedIntent.component)
    }

    @Test
    fun ensureChannels_createsHighImportanceBubbleEnabledDefaultChannel() {
        val channelManager = NotificationChannelManager(application)
        channelManager.ensureChannels()

        val channel = notificationManager.getNotificationChannel(channelManager.defaultChannelId)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
        assertTrue(channel.canBubble())
    }
}
