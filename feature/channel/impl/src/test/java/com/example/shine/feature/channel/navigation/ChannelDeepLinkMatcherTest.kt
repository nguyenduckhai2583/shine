package com.example.shine.feature.channel.navigation

import android.content.Intent
import android.net.Uri
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.AppDeepLinkMatcher
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.core.shortcut.AppShortcutManager
import com.example.shine.feature.channel.api.ChannelDeepLinks
import com.example.shine.feature.channel.api.ChannelDetailNavKey
import com.example.shine.feature.home.api.HomeNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ChannelDeepLinkMatcherTest {

    private val testHost = "test.hodfords.uk"
    private lateinit var handler: AppDeepLinkHandler

    @Before
    fun setUp() {
        handler = AppDeepLinkHandler(
            matchers = setOf(
                AppDeepLinkMatcher(
                    baseHost = testHost,
                    uriPattern = DeepLinkUri(ChannelDeepLinks.channelPattern(testHost)),
                    serializer = ChannelDetailNavKey.serializer(),
                ).withBackStack { matchResult ->
                    listOf<NavKey>(HomeNavKey, matchResult.key)
                },
                AppDeepLinkMatcher(
                    baseHost = testHost,
                    uriPattern = DeepLinkUri(ChannelDeepLinks.channelWithMessagePattern(testHost)),
                    serializer = ChannelDetailNavKey.serializer(),
                ).withBackStack { matchResult ->
                    listOf<NavKey>(HomeNavKey, matchResult.key)
                },
                ChannelShortcutMatcher().withBackStack { matchResult ->
                    listOf<NavKey>(HomeNavKey, matchResult.key)
                },
                ChannelDirectShareMatcher().withBackStack { matchResult ->
                    listOf<NavKey>(HomeNavKey, matchResult.key)
                },
            ),
        )
    }

    @Test
    fun channelUrl_whenMatched_returnsHomeAndChannelDetail() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://$testHost/chat/channels/chan-123"))

        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, ChannelDetailNavKey("chan-123"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun channelUrlWithSubdomainAndTrailingSlash_whenMatched_returnsHomeAndChannelDetail() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://acme.$testHost/chat/channels/chan-123/"))

        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, ChannelDetailNavKey("chan-123"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun channelWithMessageUrl_whenMatched_returnsHomeAndChannelDetail() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://acme.$testHost/chat/channels/chan-123/msg-999"))

        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, ChannelDetailNavKey("chan-123"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun channelShortcutExtra_whenMatched_returnsHomeAndChannelDetail() {
        val intent = Intent().apply {
            putExtra(AppShortcutManager.EXTRA_CHANNEL_ID, "chan-42")
        }

        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, ChannelDetailNavKey("chan-42"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun foreignHostUrl_whenMatched_returnsNull() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://evil.com/chat/channels/chan-123"))

        assertNull(handler.handleIntent(intent))
    }

    @Test
    fun directShareSingleImage_whenMatched_returnsHomeAndChannelDetailWithUri() {
        val uriString = "content://media/external/images/1"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(ShortcutManagerCompat.EXTRA_SHORTCUT_ID, "share_channel_c1")
            putExtra(Intent.EXTRA_STREAM, Uri.parse(uriString))
        }

        assertEquals(
            DeepLinkResult.Replace(
                listOf(
                    HomeNavKey,
                    ChannelDetailNavKey(channelId = "c1", shareImageUris = listOf(uriString)),
                ),
            ),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun directShareMultipleImages_whenMatched_returnsHomeAndChannelDetailWithUris() {
        val uri1 = "content://media/external/images/1"
        val uri2 = "content://media/external/images/2"
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putExtra(ShortcutManagerCompat.EXTRA_SHORTCUT_ID, "share_channel_c2")
            putParcelableArrayListExtra(
                Intent.EXTRA_STREAM,
                arrayListOf(Uri.parse(uri1), Uri.parse(uri2)),
            )
        }

        assertEquals(
            DeepLinkResult.Replace(
                listOf(
                    HomeNavKey,
                    ChannelDetailNavKey(channelId = "c2", shareImageUris = listOf(uri1, uri2)),
                ),
            ),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun directShareDmTarget_whenMatched_returnsNull() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(ShortcutManagerCompat.EXTRA_SHORTCUT_ID, "share_dm_d1")
        }

        assertNull(handler.handleIntent(intent))
    }
}
