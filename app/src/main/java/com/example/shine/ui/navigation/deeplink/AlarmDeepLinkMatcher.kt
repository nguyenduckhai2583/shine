package com.example.shine.ui.navigation.deeplink

import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import com.example.shine.alarm.AlarmConstants
import com.example.shine.ui.navigation.AlarmList

/**
 * [UriDeepLinkMatcher] for opening the Alarm list screen from the system alarm clock indicator.
 * Matches [AlarmConstants.OPEN_ALARMS_URI] only; the URIs used by the ringing components
 * (`shine://alarm/<id>`) are intentionally not matched.
 */
class AlarmDeepLinkMatcher : UriDeepLinkMatcher<AlarmList>(
    uriPattern = DeepLinkUri(AlarmConstants.OPEN_ALARMS_URI),
    serializer = AlarmList.serializer(),
)
