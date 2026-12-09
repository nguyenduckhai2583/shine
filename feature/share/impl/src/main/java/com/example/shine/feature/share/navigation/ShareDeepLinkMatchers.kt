package com.example.shine.feature.share.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher

internal fun shareDeepLinkMatchers(): Set<DeepLinkMatcher<NavKey, *>> = setOf(
    ShareIntentMatcher(),
)
