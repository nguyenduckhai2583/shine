package com.example.shine.feature.notification

import android.app.Application
import android.content.Context
import android.content.Intent
import com.example.shine.core.model.ConversationType
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.feature.notification.model.FcmMessageData
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class NotificationIntentResolverTest {

    private lateinit var context: Context
    private lateinit var resolver: NotificationIntentResolver

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        resolver = NotificationIntentResolver(
            context = context,
            deepLinkConfig = DeepLinkConfig(host = "shine.example.com"),
        )
    }

    @Test
    fun createContentIntent_channelWithMessage_createsChannelMessageDeepLink() {
        val intent = resolver.createContentIntent(
            FcmMessageData(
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
        val dmIntent = resolver.createContentIntent(
            FcmMessageData(
                conversationId = "dm-7",
                type = ConversationType.DIRECT,
                messageId = "msg-9",
            ),
        )
        val groupIntent = resolver.createContentIntent(
            FcmMessageData(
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
        val intent = resolver.createContentIntent(FcmMessageData())

        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(context.packageName, intent.`package`)
        assertEquals("shine://home", intent.data.toString())
    }
}
