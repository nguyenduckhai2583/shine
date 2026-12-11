package com.example.shine.feature.alarm.navigation

import android.content.Intent
import androidx.core.net.toUri
import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.feature.alarm.api.AlarmDeepLinks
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
        handler = AppDeepLinkHandler(matchers = alarmDeepLinkMatchers())
    }

    @Test
    fun openAlarmsUri_whenMatched_returnsHomeAndAlarmList() {
        val intent = Intent(Intent.ACTION_VIEW, AlarmDeepLinks.ALARMS_URI.toUri())

        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, AlarmListNavKey)),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun ringingAlarmUri_whenMatched_returnsNull() {
        val intent = Intent(Intent.ACTION_VIEW, "shine://alarm/alarm-1".toUri())
        val subPathIntent = Intent(Intent.ACTION_VIEW, "${AlarmDeepLinks.ALARMS_URI}/alarm-1".toUri())

        assertNull(handler.handleIntent(intent))
        assertNull(handler.handleIntent(subPathIntent))
    }
}
