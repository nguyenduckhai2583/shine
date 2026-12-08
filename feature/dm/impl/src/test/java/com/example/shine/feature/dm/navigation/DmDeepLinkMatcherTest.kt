package com.example.shine.feature.dm.navigation

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.content.pm.ShortcutManagerCompat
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
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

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
                DmNavigationModule.provideDmDirectShareMatcher(),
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

    @Suppress("DEPRECATION")
    @Test
    fun handleIntent_directShareDm_returnsHomeAndDmDetailWithShareImageUris() {
        val uriString = "content://media/external/images/10"
        val mockUri = mockUriRule.createMockUri(uriString)
        val bundle = mock(Bundle::class.java).apply {
            `when`(getString(ShortcutManagerCompat.EXTRA_SHORTCUT_ID)).thenReturn("share_dm_d1")
            `when`(getParcelable<Uri>(Intent.EXTRA_STREAM)).thenReturn(mockUri)
        }
        val intent = mock(Intent::class.java).apply {
            `when`(action).thenReturn(Intent.ACTION_SEND)
            `when`(type).thenReturn("image/png")
            `when`(extras).thenReturn(bundle)
        }

        assertEquals(
            DeepLinkResult.Replace(
                listOf(
                    HomeNavKey,
                    DirectMessageDetailNavKey(dmId = "d1", shareImageUris = listOf(uriString)),
                ),
            ),
            handler.handleIntent(intent),
        )
    }

    @Suppress("DEPRECATION")
    @Test
    fun handleIntent_directShareMultipleImagesToDm_returnsHomeAndDmDetailWithShareImageUris() {
        val uri1 = "content://media/external/images/1"
        val uri2 = "content://media/external/images/2"
        val mockUris = arrayListOf(
            mockUriRule.createMockUri(uri1),
            mockUriRule.createMockUri(uri2),
        )
        val bundle = mock(Bundle::class.java).apply {
            `when`(getString(ShortcutManagerCompat.EXTRA_SHORTCUT_ID)).thenReturn("share_dm_d2")
            `when`(getParcelableArrayList<Uri>(Intent.EXTRA_STREAM)).thenReturn(mockUris)
        }
        val intent = mock(Intent::class.java).apply {
            `when`(action).thenReturn(Intent.ACTION_SEND_MULTIPLE)
            `when`(type).thenReturn("image/*")
            `when`(extras).thenReturn(bundle)
        }

        assertEquals(
            DeepLinkResult.Replace(
                listOf(
                    HomeNavKey,
                    DirectMessageDetailNavKey(dmId = "d2", shareImageUris = listOf(uri1, uri2)),
                ),
            ),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun handleIntent_directShareChannelTarget_returnsNull() {
        val bundle = mock(Bundle::class.java).apply {
            `when`(getString(ShortcutManagerCompat.EXTRA_SHORTCUT_ID)).thenReturn("share_channel_c1")
        }
        val intent = mock(Intent::class.java).apply {
            `when`(action).thenReturn(Intent.ACTION_SEND)
            `when`(type).thenReturn("image/jpeg")
            `when`(extras).thenReturn(bundle)
        }

        assertNull(handler.handleIntent(intent))
    }
}
