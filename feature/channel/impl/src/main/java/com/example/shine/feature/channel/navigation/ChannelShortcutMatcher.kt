package com.example.shine.feature.channel.navigation

import android.os.Bundle
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.IntentExtrasKey
import com.example.shine.feature.shortcut.api.AppShortcutManager
import com.example.shine.feature.channel.api.ChannelDetailNavKey

internal class ChannelShortcutMatcher :
    DeepLinkMatcher<ChannelDetailNavKey, DeepLinkMatcher.MatchResult<ChannelDetailNavKey>>() {

    override fun matchRequest(request: DeepLinkRequest): MatchResult<ChannelDetailNavKey>? {
        val bundle: Bundle = request.extras[DeepLinkRequest.IntentExtrasKey] ?: return null
        val channelId = bundle.getString(AppShortcutManager.EXTRA_CHANNEL_ID)
        if (channelId.isNullOrBlank()) return null
        return MatchResult(ChannelDetailNavKey(channelId = channelId))
    }
}
