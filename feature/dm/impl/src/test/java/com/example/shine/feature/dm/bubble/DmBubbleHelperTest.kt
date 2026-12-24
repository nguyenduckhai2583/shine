package com.example.shine.feature.dm.bubble

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import com.example.shine.core.common.util.NotificationConstants
import com.example.shine.core.testing.data.testDirectMessage
import com.example.shine.feature.shortcut.api.PublishedConversationShortcut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowNotificationManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], shadows = [ShadowBubbleNotificationManager::class])
class DmBubbleHelperTest {

    private lateinit var application: Application
    private lateinit var notificationManager: NotificationManager

    @Before
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        notificationManager = application.getSystemService(NotificationManager::class.java)
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(notificationManager).setNotificationsEnabled(true)
        ShadowBubbleNotificationManager.bubblePreference = NotificationManager.BUBBLE_PREFERENCE_ALL
    }

    @Test
    fun showBubble_whenAllowed_postsConversationBubbleNotification() {
        val dm = testDirectMessage(id = "dm-7", name = "Alice")
        val shortcut = PublishedConversationShortcut(id = "share_dm_dm-7")

        val posted = DmBubbleHelper.showBubble(
            context = application,
            directMessage = dm,
            shortcut = shortcut,
            deepLinkHost = "example.com",
            messageId = "msg-3",
        )

        assertTrue(posted)
        val channel = notificationManager.getNotificationChannel(NotificationConstants.DEFAULT_CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
        assertTrue(channel.canBubble())

        val notification = shadowOf(notificationManager).getNotification("share_dm_dm-7".hashCode())
        assertNotNull(notification)
        assertEquals(Notification.CATEGORY_MESSAGE, notification.category)
        assertEquals("share_dm_dm-7", notification.shortcutId)

        val bubbleMetadata = notification.bubbleMetadata
        assertNotNull(bubbleMetadata)
        assertEquals(DmBubbleHelper.BUBBLE_DESIRED_HEIGHT_DP, bubbleMetadata!!.desiredHeight)
        assertTrue(bubbleMetadata.autoExpandBubble)
        assertTrue(bubbleMetadata.isNotificationSuppressed)

        val bubbleIntent = shadowOf(bubbleMetadata.intent).savedIntent
        assertEquals(DmBubbleActivity::class.java.name, bubbleIntent.component?.className)
        assertEquals("dm-7", bubbleIntent.getStringExtra(DmBubbleActivity.EXTRA_DM_ID))
        assertEquals("msg-3", bubbleIntent.getStringExtra(DmBubbleActivity.EXTRA_MESSAGE_ID))
    }

    @Test
    fun showBubble_whenChannelAlreadyExists_preservesExistingChannelDescription() {
        val existingChannel = NotificationChannel(
            NotificationConstants.DEFAULT_CHANNEL_ID,
            "Existing Name",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Existing Description"
            setAllowBubbles(true)
        }
        notificationManager.createNotificationChannel(existingChannel)

        val posted = DmBubbleHelper.showBubble(
            context = application,
            directMessage = testDirectMessage(id = "dm-7", name = "Alice"),
            shortcut = PublishedConversationShortcut(id = "share_dm_dm-7"),
            deepLinkHost = "example.com",
        )

        assertTrue(posted)
        val channel = notificationManager.getNotificationChannel(NotificationConstants.DEFAULT_CHANNEL_ID)
        assertEquals("Existing Name", channel.name.toString())
        assertEquals("Existing Description", channel.description)
    }

    @Test
    fun showBubble_whenPermissionDenied_returnsFalseAndDoesNotNotify() {
        shadowOf(application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val posted = DmBubbleHelper.showBubble(
            context = application,
            directMessage = testDirectMessage(id = "dm-7", name = "Alice"),
            shortcut = PublishedConversationShortcut(id = "share_dm_dm-7"),
            deepLinkHost = "example.com",
        )

        assertFalse(posted)
        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun showBubble_whenBubblesDisabledInSettings_returnsFalseAndDoesNotNotify() {
        ShadowBubbleNotificationManager.bubblePreference = NotificationManager.BUBBLE_PREFERENCE_NONE

        assertFalse(DmBubbleHelper.canShowBubble(application))
        val posted = DmBubbleHelper.showBubble(
            context = application,
            directMessage = testDirectMessage(id = "dm-7", name = "Alice"),
            shortcut = PublishedConversationShortcut(id = "share_dm_dm-7"),
            deepLinkHost = "example.com",
        )

        assertFalse(posted)
        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun showBubble_whenChannelDisabled_returnsFalseAndDoesNotNotify() {
        val channel = NotificationChannel(
            NotificationConstants.DEFAULT_CHANNEL_ID,
            "General",
            NotificationManager.IMPORTANCE_NONE,
        )
        notificationManager.createNotificationChannel(channel)

        assertFalse(DmBubbleHelper.canShowBubble(application))
        val posted = DmBubbleHelper.showBubble(
            context = application,
            directMessage = testDirectMessage(id = "dm-7", name = "Alice"),
            shortcut = PublishedConversationShortcut(id = "share_dm_dm-7"),
            deepLinkHost = "example.com",
        )

        assertFalse(posted)
        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }

    @Test
    fun canShowBubble_whenParentChannelCanBubbleIsFalseButAppAllowsAll_returnsTrue() {
        val channel = NotificationChannel(
            NotificationConstants.DEFAULT_CHANNEL_ID,
            "General",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            setAllowBubbles(false)
        }
        notificationManager.createNotificationChannel(channel)

        assertTrue(DmBubbleHelper.canShowBubble(application))
    }

    @Test
    @Config(sdk = [28])
    fun isBubblesEnabled_belowAndroidQ_returnsFalse() {
        assertFalse(DmBubbleHelper.isSupported())
        assertFalse(DmBubbleHelper.isBubblesEnabled(application))
    }
}

@Implements(NotificationManager::class)
class ShadowBubbleNotificationManager : ShadowNotificationManager() {

    @Suppress("unused")
    @Implementation
    fun getBubblePreference(): Int = bubblePreference

    companion object {
        var bubblePreference: Int = NotificationManager.BUBBLE_PREFERENCE_ALL
    }
}
