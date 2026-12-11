package com.example.shine.feature.alarm.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.feature.alarm.api.AlarmDeepLinks
import com.example.shine.feature.alarm.api.AlarmListNavKey
import com.example.shine.feature.home.api.HomeNavKey

internal fun alarmDeepLinkMatchers(): Set<DeepLinkMatcher<NavKey, *>> = setOf(
    UriDeepLinkMatcher(
        uriPattern = DeepLinkUri(AlarmDeepLinks.ALARMS_URI),
        serializer = AlarmListNavKey.serializer(),
    ).withBackStack { matchResult ->
        listOf<NavKey>(HomeNavKey, matchResult.key)
    },
)
