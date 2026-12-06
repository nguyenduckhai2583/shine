package com.example.shine.feature.dm.api

import com.example.shine.core.testing.rules.MockUriRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DmDeepLinksTest {

    @get:Rule
    val mockUriRule = MockUriRule()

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
            "https://employer.hodfords.uk/chat/direct-messages/{dmId}/.*",
            DmDeepLinks.dmWithMessagePattern("employer.hodfords.uk"),
        )
    }
}
