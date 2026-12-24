package com.example.shine.feature.map.navigation

import android.content.Intent
import androidx.core.net.toUri
import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.map.api.MapDeepLinks
import com.example.shine.feature.map.api.MapNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MapDeepLinkMatcherTest {

    private lateinit var handler: AppDeepLinkHandler

    @Before
    fun setUp() {
        handler = AppDeepLinkHandler(matchers = mapDeepLinkMatchers())
    }

    @Test
    fun showMapAction_whenMatched_returnsHomeAndMap() {
        val intent = Intent(MapDeepLinks.ACTION_SHOW_MAP)

        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, MapNavKey)),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun unrelatedIntent_whenMatched_returnsNull() {
        val intent = Intent(Intent.ACTION_VIEW, "shine://map".toUri())

        assertNull(handler.handleIntent(intent))
    }
}
