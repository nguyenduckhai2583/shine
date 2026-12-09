package com.example.shine.feature.dm.api

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DmDeepLinksTest {

    @Test
    fun dmUri_buildsExpectedHttpsUri() {
        val uri = DmDeepLinks.dmUri("employer.dev.hodfords.uk", "dm-456")
        assertEquals("https://employer.dev.hodfords.uk/chat/direct-messages/dm-456", uri.toString())
    }

    @Test
    fun dmPatterns_buildExpectedTemplates() {
        assertEquals(
            "https://employer.hodfords.uk/chat/direct-messages/{dmId}",
            DmDeepLinks.dmPattern("employer.hodfords.uk"),
        )
        assertEquals(
            "https://employer.hodfords.uk/chat/direct-messages/{dmId}/{messageId}",
            DmDeepLinks.dmWithMessagePattern("employer.hodfords.uk"),
        )
    }
}
