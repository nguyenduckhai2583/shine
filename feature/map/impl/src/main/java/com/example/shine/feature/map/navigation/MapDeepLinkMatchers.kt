package com.example.shine.feature.map.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.StaticKeyDeepLinkMatcher
import androidx.navigation3.runtime.deeplink.actionFilter
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.map.api.MapDeepLinks
import com.example.shine.feature.map.api.MapNavKey

internal fun mapDeepLinkMatchers(): Set<DeepLinkMatcher<NavKey, *>> = setOf(
    StaticKeyDeepLinkMatcher(
        key = MapNavKey,
        filters = listOf(DeepLinkMatcher.actionFilter(MapDeepLinks.ACTION_SHOW_MAP)),
    ).withBackStack { matchResult ->
        listOf<NavKey>(HomeNavKey, matchResult.key)
    },
)
