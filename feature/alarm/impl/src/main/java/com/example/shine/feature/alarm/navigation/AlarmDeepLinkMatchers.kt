package com.example.shine.feature.alarm.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.ActionExtrasKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.alarm.AlarmConstants
import com.example.shine.feature.alarm.api.AlarmListNavKey
import com.example.shine.feature.home.api.HomeNavKey

internal fun alarmDeepLinkMatchers(): Set<DeepLinkMatcher<NavKey, *>> = setOf(
    object : DeepLinkMatcher<AlarmListNavKey, DeepLinkMatcher.MatchResult<AlarmListNavKey>>() {
        override fun matchRequest(request: DeepLinkRequest): MatchResult<AlarmListNavKey>? =
            if (request.extras[DeepLinkRequest.ActionExtrasKey] == AlarmConstants.ACTION_SHOW_ALARMS) {
                MatchResult(AlarmListNavKey)
            } else {
                null
            }
    }.withBackStack { matchResult ->
        listOf<NavKey>(HomeNavKey, matchResult.key)
    },
)
