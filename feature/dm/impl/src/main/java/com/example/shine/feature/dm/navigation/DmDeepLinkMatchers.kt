package com.example.shine.feature.dm.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.core.navigation.deeplink.AppDeepLinkMatcher
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.feature.dm.api.DirectMessageDetailNavKey
import com.example.shine.feature.dm.api.DmDeepLinks
import com.example.shine.feature.home.api.HomeNavKey

internal fun dmDeepLinkMatchers(
    config: DeepLinkConfig,
): Set<DeepLinkMatcher<NavKey, *>> = setOf(
    AppDeepLinkMatcher(
        baseHost = config.host,
        uriPattern = DeepLinkUri(DmDeepLinks.dmPattern(config.host)),
        serializer = DirectMessageDetailNavKey.serializer(),
    ).withBackStack { matchResult ->
        listOf<NavKey>(HomeNavKey, matchResult.key)
    },
    AppDeepLinkMatcher(
        baseHost = config.host,
        uriPattern = DeepLinkUri(DmDeepLinks.dmWithMessagePattern(config.host)),
        serializer = DirectMessageDetailNavKey.serializer(),
    ).withBackStack { matchResult ->
        listOf<NavKey>(HomeNavKey, matchResult.key)
    },
    DmDirectShareMatcher().withBackStack { matchResult ->
        listOf<NavKey>(HomeNavKey, matchResult.key)
    },
)
