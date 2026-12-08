package com.example.shine.feature.alarm.navigation

import android.content.Intent
import android.net.Uri
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.alarm.AlarmConstants
import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.feature.alarm.api.AlarmListNavKey
import com.example.shine.feature.home.api.HomeNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AlarmDeepLinkMatcherTest {

    private lateinit var handler: AppDeepLinkHandler

    @Before
    fun setUp() {
        handler = AppDeepLinkHandler(
            matchers = setOf(
                UriDeepLinkMatcher(
                    uriPattern = DeepLinkUri(AlarmConstants.OPEN_ALARMS_URI),
                    serializer = AlarmListNavKey.serializer(),
                ).withBackStack { matchResult ->
                    listOf<NavKey>(HomeNavKey, matchResult.key)
                },
            ),
        )
    }

    @Test
    fun openAlarmsUri_whenMatched_returnsHomeAndAlarmList() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(AlarmConstants.OPEN_ALARMS_URI))

        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, AlarmListNavKey)),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun ringingAlarmUri_whenMatched_returnsNull() {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("shine://alarm/alarm-1"))
        val subPathIntent = Intent(Intent.ACTION_VIEW, Uri.parse("${AlarmConstants.OPEN_ALARMS_URI}/alarm-1"))

        assertNull(handler.handleIntent(intent))
        assertNull(handler.handleIntent(subPathIntent))
    }
}
