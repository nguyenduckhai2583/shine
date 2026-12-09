package com.example.shine.feature.alarm.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.alarm.AlarmConstants
import com.example.shine.feature.alarm.api.AlarmListNavKey
import com.example.shine.feature.home.api.HomeNavKey

internal fun alarmDeepLinkMatchers(): Set<DeepLinkMatcher<NavKey, *>> = setOf(
    UriDeepLinkMatcher(
        uriPattern = DeepLinkUri(AlarmConstants.OPEN_ALARMS_URI),
        serializer = AlarmListNavKey.serializer(),
    ).withBackStack { matchResult ->
        listOf<NavKey>(HomeNavKey, matchResult.key)
    },
)
