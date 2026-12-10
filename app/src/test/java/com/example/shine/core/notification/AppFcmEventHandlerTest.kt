package com.example.shine.core.notification

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import com.example.shine.core.data.sync.FcmTokenSyncScheduler
import com.example.shine.core.fcm.FcmMessageDataDto
import com.example.shine.core.fcm.FcmNotificationPayload
import com.example.shine.core.model.ConversationType
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [33])
class AppFcmEventHandlerTest {

    private class FakeFcmTokenSyncScheduler : FcmTokenSyncScheduler {
        val scheduledTokens = mutableListOf<String?>()

        override fun scheduleTokenSync(token: String?) {
            scheduledTokens += token
        }

        override fun cancelSync() = Unit
    }

    private lateinit var application: Application
    private lateinit var notificationManager: NotificationManager
    private lateinit var tokenSyncScheduler: FakeFcmTokenSyncScheduler
    private lateinit var handler: AppFcmEventHandler

    @Before
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        notificationManager = application.getSystemService(NotificationManager::class.java)
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(notificationManager).setNotificationsEnabled(true)

        tokenSyncScheduler = FakeFcmTokenSyncScheduler()
        handler = AppFcmEventHandler(
            notificationHelper = NotificationHelper(
                context = application,
                channelManager = NotificationChannelManager(application),
            ),
            fcmTokenSyncScheduler = tokenSyncScheduler,
            intentFactory = PushNotificationIntentFactory(
                context = application,
                deepLinkConfig = DeepLinkConfig(host = "shine.example.com"),
            ),
        )
    }

    @Test
    fun onNewToken_schedulesTokenSync() {
        handler.onNewToken("new-fcm-token")

        assertEquals(listOf<String?>("new-fcm-token"), tokenSyncScheduler.scheduledTokens)
    }

    @Test
    fun onNotificationReceived_postsNotificationWithDeepLinkIntent() {
        handler.onNotificationReceived(
            FcmNotificationPayload(
                title = "#general",
                description = "Hello Shine",
                data = FcmMessageDataDto(
                    conversationId = "ch-1",
                    messageId = "msg-5",
                    type = ConversationType.CHANNEL,
                ),
            ),
        )

        val posted = shadowOf(notificationManager).getNotification("msg-5".hashCode())
        assertNotNull(posted)
        assertEquals(
            "https://shine.example.com/chat/channels/ch-1/msg-5",
            shadowOf(posted.contentIntent).savedIntent.data.toString(),
        )
    }
}
