package com.example.shine.feature.channel.navigation

import android.os.Bundle
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.IntentExtrasKey
import com.example.shine.core.navigation.deeplink.ShareImageUriExtractor
import com.example.shine.feature.shortcut.api.AppShortcutManager
import com.example.shine.feature.channel.api.ChannelDetailNavKey

internal class ChannelDirectShareMatcher :
    DeepLinkMatcher<ChannelDetailNavKey, DeepLinkMatcher.MatchResult<ChannelDetailNavKey>>() {

    override fun matchRequest(request: DeepLinkRequest): MatchResult<ChannelDetailNavKey>? {
        if (!ShareImageUriExtractor.isImageShareRequest(request)) return null

        val bundle: Bundle = request.extras[DeepLinkRequest.IntentExtrasKey] ?: return null
        val shortcutId = bundle.getString(ShortcutManagerCompat.EXTRA_SHORTCUT_ID) ?: return null
        if (!shortcutId.startsWith(AppShortcutManager.SHARE_CHANNEL_ID_PREFIX)) return null

        val channelId = shortcutId.removePrefix(AppShortcutManager.SHARE_CHANNEL_ID_PREFIX)
        if (channelId.isBlank()) return null

        return MatchResult(
            ChannelDetailNavKey(
                channelId = channelId,
                shareImageUris = ShareImageUriExtractor.extractContentImageUris(request),
            ),
        )
    }
}
