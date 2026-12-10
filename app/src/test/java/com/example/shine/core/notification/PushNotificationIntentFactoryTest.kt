package com.example.shine.core.notification

import android.app.Application
import android.content.Context
import android.content.Intent
import com.example.shine.core.fcm.FcmMessageDataDto
import com.example.shine.core.model.ConversationType
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class PushNotificationIntentFactoryTest {

    private lateinit var context: Context
    private lateinit var factory: PushNotificationIntentFactory

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        factory = PushNotificationIntentFactory(
            context = context,
            deepLinkConfig = DeepLinkConfig(host = "shine.example.com"),
        )
    }

    @Test
    fun createContentIntent_channelWithMessage_createsChannelMessageDeepLink() {
        val intent = factory.createContentIntent(
            FcmMessageDataDto(
                conversationId = "ch-1",
                type = ConversationType.CHANNEL,
                messageId = "msg-42",
            ),
        )

        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(context.packageName, intent.`package`)
        assertEquals("https://shine.example.com/chat/channels/ch-1/msg-42", intent.data.toString())
    }

    @Test
    fun createContentIntent_directOrGroup_createsDmDeepLink() {
        val dmIntent = factory.createContentIntent(
            FcmMessageDataDto(
                conversationId = "dm-7",
                type = ConversationType.DIRECT,
                messageId = "msg-9",
            ),
        )
        val groupIntent = factory.createContentIntent(
            FcmMessageDataDto(
                conversationId = "grp-3",
                type = ConversationType.GROUP,
                messageId = null,
            ),
        )

        assertEquals("https://shine.example.com/chat/direct-messages/dm-7/msg-9", dmIntent.data.toString())
        assertEquals("https://shine.example.com/chat/direct-messages/grp-3", groupIntent.data.toString())
    }

    @Test
    fun createContentIntent_nullConversationId_createsHomeIntent() {
        val intent = factory.createContentIntent(FcmMessageDataDto())

        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(context.packageName, intent.`package`)
        assertEquals("shine://home", intent.data.toString())
    }
}
