package com.example.shine.core.fcm

import android.os.Bundle
import com.example.shine.core.model.ConversationType
import com.google.firebase.messaging.RemoteMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DefaultFirebaseMessagingServiceTest {

    private class FakeFcmEventHandler : FcmEventHandler {
        val receivedTokens = mutableListOf<String>()
        val receivedPayloads = mutableListOf<FcmNotificationPayload>()

        override fun onNewToken(token: String) {
            receivedTokens += token
        }

        override fun onNotificationReceived(payload: FcmNotificationPayload) {
            receivedPayloads += payload
        }
    }

    private lateinit var eventHandler: FakeFcmEventHandler
    private lateinit var service: DefaultFirebaseMessagingService

    @Before
    fun setUp() {
        eventHandler = FakeFcmEventHandler()
        service = Robolectric.buildService(DefaultFirebaseMessagingService::class.java).get().apply {
            fcmEventHandler = eventHandler
        }
    }

    @Test
    fun onNewToken_forwardsTokenToEventHandler() {
        service.onNewToken("new-fcm-token")

        assertEquals(listOf("new-fcm-token"), eventHandler.receivedTokens)
    }

    @Test
    fun onMessageReceived_validPayload_forwardsParsedPayloadToEventHandler() {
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

        assertEquals(
            listOf(
                FcmNotificationPayload(
                    title = "#general",
                    description = "Hello Shine",
                    data = FcmMessageDataDto(
                        conversationId = "ch-1",
                        messageId = "msg-5",
                        type = ConversationType.CHANNEL,
                    ),
                ),
            ),
            eventHandler.receivedPayloads,
        )
    }

    @Test
    fun onMessageReceived_invalidPayload_ignoresEvent() {
        val invalidMessage = RemoteMessage(
            Bundle().apply {
                putString("conversationId", "ch-1")
            },
        )

        service.onMessageReceived(invalidMessage)

        assertTrue(eventHandler.receivedPayloads.isEmpty())
    }
}
