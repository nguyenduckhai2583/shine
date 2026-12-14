package com.example.shine.feature.notification.parser

import com.example.shine.core.model.ConversationType
import com.example.shine.feature.notification.model.FcmMessageData
import com.example.shine.feature.notification.model.FcmNotificationPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FcmMessageParserTest {

    @Test
    fun parse_channelMessage_returnsPayloadWithData() {
        val payload = FcmMessageParser.parse(
            rawData = mapOf(
                "conversationId" to "ch-1",
                "messageId" to "msg-10",
                "type" to "CHANNEL",
            ),
            title = "#engineering",
            description = "Build passed",
        )

        assertEquals(
            FcmNotificationPayload(
                title = "#engineering",
                description = "Build passed",
                data = FcmMessageData(
                    conversationId = "ch-1",
                    messageId = "msg-10",
                    type = ConversationType.CHANNEL,
                ),
            ),
            payload,
        )
    }

    @Test
    fun parse_directAndGroupMessages_parsesConversationTypes() {
        val dmPayload = FcmMessageParser.parse(
            rawData = mapOf(
                "conversationId" to "dm-1",
                "messageId" to "msg-1",
                "type" to "direct",
            ),
            title = "Jane",
            description = "Ping",
        )
        val groupPayload = FcmMessageParser.parse(
            rawData = mapOf(
                "conversationId" to "grp-1",
                "messageId" to "msg-2",
                "type" to "GROUP",
            ),
            title = "Mobile",
            description = "Standup",
        )

        assertEquals(ConversationType.DIRECT, dmPayload?.data?.type)
        assertEquals(ConversationType.GROUP, groupPayload?.data?.type)
    }

    @Test
    fun parse_unknownEnumType_fallsBackToChannel() {
        val payload = FcmMessageParser.parse(
            rawData = mapOf(
                "conversationId" to "ch-9",
                "type" to "UNKNOWN_TYPE",
            ),
            title = "Alert",
            description = "Body",
        )

        assertEquals(ConversationType.CHANNEL, payload?.data?.type)
    }

    @Test
    fun parse_validTitleAndDescription_returnsPayload() {
        val payload = FcmMessageParser.parse(
            rawData = mapOf("conversationId" to "ch-1"),
            title = "Workspace alert",
            description = "Maintenance tonight",
        )

        assertEquals(
            FcmNotificationPayload(
                title = "Workspace alert",
                description = "Maintenance tonight",
                data = FcmMessageData(conversationId = "ch-1"),
            ),
            payload,
        )
    }

    @Test
    fun parse_missingTitleOrDescription_returnsNull() {
        val blankDescription = FcmMessageParser.parse(
            rawData = emptyMap(),
            title = "Only title",
            description = "   ",
        )
        val nullTitle = FcmMessageParser.parse(
            rawData = emptyMap(),
            description = "Only description",
        )

        assertNull(blankDescription)
        assertNull(nullTitle)
    }
}
