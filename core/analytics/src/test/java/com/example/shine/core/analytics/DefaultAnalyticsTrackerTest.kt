package com.example.shine.core.analytics

import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.eq
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DefaultAnalyticsTrackerTest {

    private lateinit var firebaseAnalytics: FirebaseAnalytics
    private lateinit var analyticsTracker: DefaultAnalyticsTracker

    @Before
    fun setUp() {
        firebaseAnalytics = mock(FirebaseAnalytics::class.java)
        analyticsTracker = DefaultAnalyticsTracker(firebaseAnalytics)
    }

    @Test
    fun setUserId_forwardsToFirebaseAnalytics() {
        analyticsTracker.setUserId("user-42")

        verify(firebaseAnalytics).setUserId("user-42")
    }

    @Test
    fun logEvent_forwardsNullBundle_whenParamsEmpty() {
        analyticsTracker.logEvent("map_opened")

        verify(firebaseAnalytics).logEvent("map_opened", null)
    }

    @Test
    fun logEvent_forwardsBundleWithParams_whenParamsProvided() {
        analyticsTracker.logEvent("map_opened", mapOf("source" to "settings"))

        val captor = ArgumentCaptor.forClass(Bundle::class.java)
        verify(firebaseAnalytics).logEvent(eq("map_opened"), captor.capture())
        val captured = captor.value
        assertNotNull(captured)
        assertEquals("settings", captured.getString("source"))
    }
}
