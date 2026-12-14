package com.example.shine.feature.notification.service

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.os.Bundle
import com.example.shine.core.data.sync.FcmTokenSyncScheduler
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.feature.notification.NotificationChannelManager
import com.example.shine.feature.notification.NotificationHelper
import com.example.shine.feature.notification.NotificationIntentResolver
import com.google.firebase.messaging.RemoteMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [33])
class AppFirebaseMessagingServiceTest {

    private class FakeFcmTokenSyncScheduler : FcmTokenSyncScheduler {
        val scheduledTokens = mutableListOf<String?>()
        var cancelled = false

        override fun scheduleTokenSync(token: String?) {
            scheduledTokens += token
        }

        override fun cancelSync() {
            cancelled = true
        }
    }

    private lateinit var application: Application
    private lateinit var notificationManager: NotificationManager
    private lateinit var tokenSyncScheduler: FakeFcmTokenSyncScheduler
    private lateinit var service: AppFirebaseMessagingService

    @Before
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        notificationManager = application.getSystemService(NotificationManager::class.java)
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(notificationManager).setNotificationsEnabled(true)

        tokenSyncScheduler = FakeFcmTokenSyncScheduler()
        service = Robolectric.buildService(AppFirebaseMessagingService::class.java).get().apply {
            notificationHelper = NotificationHelper(
                context = application,
                channelManager = NotificationChannelManager(application),
            )
            fcmTokenSyncScheduler = tokenSyncScheduler
            intentResolver = NotificationIntentResolver(
                context = application,
                deepLinkConfig = DeepLinkConfig(host = "shine.example.com"),
            )
        }
    }

    @Test
    fun onNewToken_schedulesTokenSync() {
        service.onNewToken("new-fcm-token")

        assertEquals(listOf("new-fcm-token"), tokenSyncScheduler.scheduledTokens)
    }

    @Test
    fun onMessageReceived_validPayload_postsNotificationWithDeepLink() {
        val remoteMessage = RemoteMessage(
            Bundle().apply {
                putString("conversationId", "ch-1")
                putString("messageId", "msg-5")
                putString("type", "CHANNEL")
                putString("gcm.n.e", "1")
                putString("gcm.n.title", "#general")
                putString("gcm.n.body", "Hello Shine")
            },
        )

        service.onMessageReceived(remoteMessage)

        val posted = shadowOf(notificationManager).getNotification("msg-5".hashCode())
        assertNotNull(posted)
        assertEquals("#general", posted.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Hello Shine", posted.extras.getString(Notification.EXTRA_TEXT))
        assertEquals(
            "https://shine.example.com/chat/channels/ch-1/msg-5",
            shadowOf(posted.contentIntent).savedIntent.data.toString(),
        )
    }

    @Test
    fun onMessageReceived_invalidPayload_doesNotPostNotification() {
        val invalidMessage = RemoteMessage(
            Bundle().apply {
                putString("conversationId", "ch-1")
            },
        )

        service.onMessageReceived(invalidMessage)

        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }
}
