package com.example.shine.feature.channel.navigation

import android.content.Intent
import android.os.Bundle
import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.core.shortcut.AppShortcutManager
import com.example.shine.core.testing.rules.MockUriRule
import com.example.shine.feature.channel.api.ChannelDetailNavKey
import com.example.shine.feature.home.api.HomeNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class ChannelDeepLinkMatcherTest {

    @get:Rule
    val mockUriRule = MockUriRule()

    private lateinit var handler: AppDeepLinkHandler

    @Before
    fun setUp() {
        val config = DeepLinkConfig(host = "test.hodfords.uk")
        handler = AppDeepLinkHandler(
            matchers = setOf(
                ChannelNavigationModule.provideChannelDeepLinkMatcher(config),
                ChannelNavigationModule.provideChannelWithMessageDeepLinkMatcher(config),
                ChannelNavigationModule.provideChannelShortcutMatcher(),
            ),
        )
    }

    @Test
    fun handleIntent_channelUrl_returnsHomeAndChannelDetail() {
        val intent = mockUriRule.createViewIntent("https://test.hodfords.uk/chat/channels/chan-123")
        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, ChannelDetailNavKey("chan-123"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun handleIntent_channelUrlWithSubdomainAndTrailingSlash_returnsHomeAndChannelDetail() {
        val intent = mockUriRule.createViewIntent("https://acme.test.hodfords.uk/chat/channels/chan-123/")
        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, ChannelDetailNavKey("chan-123"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun handleIntent_channelWithMessageUrl_returnsHomeAndChannelDetail() {
        val intent = mockUriRule.createViewIntent("https://acme.test.hodfords.uk/chat/channels/chan-123/msg-999")
        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, ChannelDetailNavKey("chan-123"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun handleIntent_channelShortcutExtra_returnsHomeAndChannelDetail() {
        val bundle = mock(Bundle::class.java)
        `when`(bundle.getString(AppShortcutManager.EXTRA_CHANNEL_ID)).thenReturn("chan-42")
        val intent = mock(Intent::class.java)
        `when`(intent.extras).thenReturn(bundle)

        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, ChannelDetailNavKey("chan-42"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun handleIntent_unmatchedHost_returnsNull() {
        val intent = mockUriRule.createViewIntent("https://evil.com/chat/channels/chan-123")
        assertNull(handler.handleIntent(intent))
    }
}
