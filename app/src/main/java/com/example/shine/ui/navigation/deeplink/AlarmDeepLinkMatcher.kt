package com.example.shine.ui.navigation.deeplink

import android.os.Bundle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.IntentExtrasKey
import com.example.shine.alarm.AlarmConstants
import com.example.shine.ui.navigation.AlarmList

/**
 * [DeepLinkMatcher] for opening the Alarm list screen from system alarm clock intents.
 */
class AlarmDeepLinkMatcher : DeepLinkMatcher<NavKey, DeepLinkMatcher.MatchResult<NavKey>>() {

    override fun matchRequest(request: DeepLinkRequest): MatchResult<NavKey>? {
        val bundle: Bundle = request.extras[DeepLinkRequest.IntentExtrasKey] ?: return null
        if (!bundle.getBoolean(AlarmConstants.EXTRA_OPEN_ALARMS, false)) return null
        return MatchResult(AlarmList)
    }
}
