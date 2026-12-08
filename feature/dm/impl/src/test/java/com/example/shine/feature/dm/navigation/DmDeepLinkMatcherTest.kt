package com.example.shine.feature.dm.navigation

import android.content.Intent
import android.net.Uri
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.AppDeepLinkMatcher
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.feature.dm.api.DirectMessageDetailNavKey
import com.example.shine.feature.dm.api.DmDeepLinks
import com.example.shine.feature.home.api.HomeNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DmDeepLinkMatcherTest {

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
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://$testHost/chat/direct-messages/dm-123"))

        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, DirectMessageDetailNavKey("dm-123"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun dmUrlWithSubdomainAndMessage_whenMatched_returnsHomeAndDmDetail() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://ws.$testHost/chat/direct-messages/dm-123/msg-555/"))

        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, DirectMessageDetailNavKey("dm-123"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun unmatchedChannelPath_whenMatched_returnsNull() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://$testHost/chat/channels/chan-1"))

        assertNull(handler.handleIntent(intent))
    }

    @Test
    fun directShareSingleImage_whenMatched_returnsHomeAndDmDetailWithUri() {
        val uriString = "content://media/external/images/10"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(ShortcutManagerCompat.EXTRA_SHORTCUT_ID, "share_dm_d1")
            putExtra(Intent.EXTRA_STREAM, Uri.parse(uriString))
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

    @Test
    fun directShareMultipleImages_whenMatched_returnsHomeAndDmDetailWithUris() {
        val uri1 = "content://media/external/images/1"
        val uri2 = "content://media/external/images/2"
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putExtra(ShortcutManagerCompat.EXTRA_SHORTCUT_ID, "share_dm_d2")
            putParcelableArrayListExtra(
                Intent.EXTRA_STREAM,
                arrayListOf(Uri.parse(uri1), Uri.parse(uri2)),
            )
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
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(ShortcutManagerCompat.EXTRA_SHORTCUT_ID, "share_channel_c1")
        }

        assertNull(handler.handleIntent(intent))
    }
}
