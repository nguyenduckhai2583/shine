package com.example.shine.feature.profile.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.feature.home.api.HomeNavKey

internal fun profileDeepLinkMatchers(): Set<DeepLinkMatcher<NavKey, *>> = setOf(
    ProfileShortcutMatcher().withBackStack { matchResult ->
        listOf<NavKey>(HomeNavKey, matchResult.key)
    },
)
