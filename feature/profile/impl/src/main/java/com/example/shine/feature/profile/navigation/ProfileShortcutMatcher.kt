package com.example.shine.feature.profile.navigation

import android.os.Bundle
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.IntentExtrasKey
import com.example.shine.feature.shortcut.api.AppShortcutManager
import com.example.shine.feature.profile.api.ProfileNavKey

internal class ProfileShortcutMatcher :
    DeepLinkMatcher<ProfileNavKey, DeepLinkMatcher.MatchResult<ProfileNavKey>>() {

    override fun matchRequest(request: DeepLinkRequest): MatchResult<ProfileNavKey>? {
        val bundle: Bundle = request.extras[DeepLinkRequest.IntentExtrasKey] ?: return null
        val shortcutAction = bundle.getString(AppShortcutManager.EXTRA_SHORTCUT_ACTION)
        if (shortcutAction != AppShortcutManager.ACTION_OPEN_PROFILE) return null
        return MatchResult(ProfileNavKey)
    }
}
