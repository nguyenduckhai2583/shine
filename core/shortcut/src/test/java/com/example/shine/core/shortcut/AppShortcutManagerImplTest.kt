package com.example.shine.core.shortcut

import com.example.shine.feature.channel.api.ChannelDeepLinks
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppShortcutManagerImplTest {

    @Test
    fun channelDeepLink_matchesExpectedShortcutUri() {
        val uri = ChannelDeepLinks.channelUri("employer.dev.hodfords.uk", "chan-99")
        assertEquals("https://employer.dev.hodfords.uk/chat/channels/chan-99", uri.toString())
    }
}
