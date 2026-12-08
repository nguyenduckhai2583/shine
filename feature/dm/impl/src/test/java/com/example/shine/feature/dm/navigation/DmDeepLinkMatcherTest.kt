package com.example.shine.feature.dm.navigation

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.AppDeepLinkMatcher
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.core.testing.rules.MockUriRule
import com.example.shine.feature.dm.api.DirectMessageDetailNavKey
import com.example.shine.feature.dm.api.DmDeepLinks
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

    private val testHost = "test.hodfords.uk"
    private lateinit var handler: AppDeepLinkHandler

    @Before
    fun setUp() {
        handler = AppDeepLinkHandler(
            matchers = setOf(
                AppDeepLinkMatcher(
                    baseHost = testHost,
                    uriPattern = DeepLinkUri(DmDeepLinks.dmPattern(testHost)),
                    serializer = DirectMessageDetailNavKey.serializer(),
                ).withBackStack { matchResult ->
                    listOf<NavKey>(HomeNavKey, matchResult.key)
                },
                AppDeepLinkMatcher(
                    baseHost = testHost,
                    uriPattern = DeepLinkUri(DmDeepLinks.dmWithMessagePattern(testHost)),
                    serializer = DirectMessageDetailNavKey.serializer(),
                ).withBackStack { matchResult ->
                    listOf<NavKey>(HomeNavKey, matchResult.key)
                },
                DmDirectShareMatcher().withBackStack { matchResult ->
                    listOf<NavKey>(HomeNavKey, matchResult.key)
                },
            ),
        )
    }

    @Test
    fun dmUrl_whenMatched_returnsHomeAndDmDetail() {
        val intent = mockUriRule.createViewIntent("https://$testHost/chat/direct-messages/dm-123")

        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, DirectMessageDetailNavKey("dm-123"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun dmUrlWithSubdomainAndMessage_whenMatched_returnsHomeAndDmDetail() {
        val intent = mockUriRule.createViewIntent("https://ws.$testHost/chat/direct-messages/dm-123/msg-555/")

        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, DirectMessageDetailNavKey("dm-123"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun unmatchedChannelPath_whenMatched_returnsNull() {
        val intent = mockUriRule.createViewIntent("https://$testHost/chat/channels/chan-1")

        assertNull(handler.handleIntent(intent))
    }

    @Suppress("DEPRECATION")
    @Test
    fun directShareSingleImage_whenMatched_returnsHomeAndDmDetailWithUri() {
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
    fun directShareMultipleImages_whenMatched_returnsHomeAndDmDetailWithUris() {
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
    fun directShareChannelTarget_whenMatched_returnsNull() {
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
