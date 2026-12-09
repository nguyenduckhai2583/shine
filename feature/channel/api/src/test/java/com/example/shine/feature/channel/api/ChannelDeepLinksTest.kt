package com.example.shine.feature.channel.api

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ChannelDeepLinksTest {

    @Test
    fun channelUri_buildsExpectedHttpsUri() {
        val uri = ChannelDeepLinks.channelUri("employer.dev.hodfords.uk", "general-123")
        assertEquals("https://employer.dev.hodfords.uk/chat/channels/general-123", uri.toString())
    }

    @Test
    fun channelPatterns_buildExpectedTemplates() {
        assertEquals(
            "https://employer.hodfords.uk/chat/channels/{channelId}",
            ChannelDeepLinks.channelPattern("employer.hodfords.uk"),
        )
        assertEquals(
            "https://employer.hodfords.uk/chat/channels/{channelId}/{messageId}",
            ChannelDeepLinks.channelWithMessagePattern("employer.hodfords.uk"),
        )
    }
}
