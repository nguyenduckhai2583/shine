package com.example.shine.feature.share.navigation

import android.os.Bundle
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.IntentExtrasKey
import com.example.shine.core.navigation.deeplink.ShareImageUriExtractor
import com.example.shine.feature.share.api.ShareNavKey

internal class ShareIntentMatcher :
    DeepLinkMatcher<ShareNavKey, DeepLinkMatcher.MatchResult<ShareNavKey>>() {

    override fun matchRequest(request: DeepLinkRequest): MatchResult<ShareNavKey>? {
        if (!ShareImageUriExtractor.isImageShareRequest(request)) return null

        val bundle: Bundle? = request.extras[DeepLinkRequest.IntentExtrasKey]
        if (!bundle?.getString(ShortcutManagerCompat.EXTRA_SHORTCUT_ID).isNullOrBlank()) return null

        val validUris = ShareImageUriExtractor.extractContentImageUris(request)
        if (validUris.isEmpty()) return null

        return MatchResult(ShareNavKey(imageUris = validUris))
    }
}
