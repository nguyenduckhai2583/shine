package com.example.shine.feature.channel.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.core.navigation.deeplink.AppDeepLinkMatcher
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.feature.channel.api.ChannelDeepLinks
import com.example.shine.feature.channel.api.ChannelDetailNavKey
import com.example.shine.feature.home.api.HomeNavKey

internal fun channelDeepLinkMatchers(
    config: DeepLinkConfig,
): Set<DeepLinkMatcher<NavKey, *>> = setOf(
    AppDeepLinkMatcher(
        baseHost = config.host,
        uriPattern = DeepLinkUri(ChannelDeepLinks.channelPattern(config.host)),
        serializer = ChannelDetailNavKey.serializer(),
    ).withBackStack { matchResult ->
        listOf<NavKey>(HomeNavKey, matchResult.key)
    },
    AppDeepLinkMatcher(
        baseHost = config.host,
        uriPattern = DeepLinkUri(ChannelDeepLinks.channelWithMessagePattern(config.host)),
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
)
