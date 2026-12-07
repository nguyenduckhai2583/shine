package com.example.shine.feature.dm.navigation

import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.core.testing.rules.MockUriRule
import com.example.shine.feature.dm.api.DirectMessageDetailNavKey
import com.example.shine.feature.home.api.HomeNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class DmDeepLinkMatcherTest {

    @get:Rule
    val mockUriRule = MockUriRule()

    private lateinit var handler: AppDeepLinkHandler

    @Before
    fun setUp() {
        val config = DeepLinkConfig(host = "test.hodfords.uk")
        handler = AppDeepLinkHandler(
            matchers = setOf(
                DmNavigationModule.provideDmDeepLinkMatcher(config),
                DmNavigationModule.provideDmWithMessageDeepLinkMatcher(config),
            ),
        )
    }

    @Test
    fun handleIntent_dmUrl_returnsHomeAndDmDetail() {
        val intent = mockUriRule.createViewIntent("https://test.hodfords.uk/chat/direct-messages/dm-123")
        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, DirectMessageDetailNavKey("dm-123"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun handleIntent_dmUrlWithSubdomainAndMessage_returnsHomeAndDmDetail() {
        val intent = mockUriRule.createViewIntent("https://ws.test.hodfords.uk/chat/direct-messages/dm-123/msg-555/")
        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, DirectMessageDetailNavKey("dm-123"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun handleIntent_unmatchedPath_returnsNull() {
        val intent = mockUriRule.createViewIntent("https://test.hodfords.uk/chat/channels/chan-1")
        assertNull(handler.handleIntent(intent))
    }
}
