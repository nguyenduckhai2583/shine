package com.example.shine.feature.channel.api

import com.example.shine.core.testing.rules.MockUriRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ChannelDeepLinksTest {

    @get:Rule
    val mockUriRule = MockUriRule()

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
            "https://employer.hodfords.uk/chat/channels/{channelId}/.*",
            ChannelDeepLinks.channelWithMessagePattern("employer.hodfords.uk"),
        )
    }
}
