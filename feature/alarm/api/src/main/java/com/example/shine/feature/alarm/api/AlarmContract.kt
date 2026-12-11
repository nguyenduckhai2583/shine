package com.example.shine.feature.alarm.api

import com.example.shine.core.navigation.AuthenticatedNavKey
import com.example.shine.core.navigation.deeplink.InternalDeepLinks
import kotlinx.serialization.Serializable

@Serializable
data object AlarmListNavKey : AuthenticatedNavKey

object AlarmDeepLinks {
    const val HOST_ALARMS = "alarms"
    const val ALARMS_URI = "${InternalDeepLinks.SCHEME_SHINE}://$HOST_ALARMS"
}
