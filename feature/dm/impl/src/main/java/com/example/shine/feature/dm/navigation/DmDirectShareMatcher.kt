package com.example.shine.feature.dm.navigation

import android.os.Bundle
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.IntentExtrasKey
import com.example.shine.core.navigation.deeplink.ShareImageUriExtractor
import com.example.shine.feature.shortcut.api.AppShortcutManager
import com.example.shine.feature.dm.api.DirectMessageDetailNavKey

internal class DmDirectShareMatcher :
    DeepLinkMatcher<DirectMessageDetailNavKey, DeepLinkMatcher.MatchResult<DirectMessageDetailNavKey>>() {

    override fun matchRequest(request: DeepLinkRequest): MatchResult<DirectMessageDetailNavKey>? {
        if (!ShareImageUriExtractor.isImageShareRequest(request)) return null

        val bundle: Bundle = request.extras[DeepLinkRequest.IntentExtrasKey] ?: return null
        val shortcutId = bundle.getString(ShortcutManagerCompat.EXTRA_SHORTCUT_ID) ?: return null
        if (!shortcutId.startsWith(AppShortcutManager.SHARE_DM_ID_PREFIX)) return null

        val dmId = shortcutId.removePrefix(AppShortcutManager.SHARE_DM_ID_PREFIX)
        if (dmId.isBlank()) return null

        return MatchResult(
            DirectMessageDetailNavKey(
                dmId = dmId,
                shareImageUris = ShareImageUriExtractor.extractContentImageUris(request),
            ),
        )
    }
}
