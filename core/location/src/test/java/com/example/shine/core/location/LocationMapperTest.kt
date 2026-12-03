package com.example.shine.core.location

import android.location.Location
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class LocationMapperTest {

    @Test
    fun toUserLocation_withAccuracy_mapsAllFields() {
        val location = mock(Location::class.java).apply {
            `when`(latitude).thenReturn(10.776889)
            `when`(longitude).thenReturn(106.700806)
            `when`(hasAccuracy()).thenReturn(true)
            `when`(accuracy).thenReturn(12.5f)
            `when`(time).thenReturn(1_700_000_000_000L)
        }

        val mapped = location.toUserLocation(isApproximate = false)

        assertEquals(10.776889, mapped.latitude, 0.0)
        assertEquals(106.700806, mapped.longitude, 0.0)
        assertEquals(12.5f, mapped.accuracyMeters)
        assertEquals(1_700_000_000_000L, mapped.timestampMillis)
        assertFalse(mapped.isApproximate)
    }

    @Test
    fun toUserLocation_withoutAccuracyAndApproximate_setsNullAccuracyAndTrueFlag() {
        val location = mock(Location::class.java).apply {
            `when`(latitude).thenReturn(21.0285)
            `when`(longitude).thenReturn(105.8542)
            `when`(hasAccuracy()).thenReturn(false)
            `when`(time).thenReturn(1_700_000_001_000L)
        }

        val mapped = location.toUserLocation(isApproximate = true)

        assertEquals(21.0285, mapped.latitude, 0.0)
        assertEquals(105.8542, mapped.longitude, 0.0)
        assertNull(mapped.accuracyMeters)
        assertEquals(1_700_000_001_000L, mapped.timestampMillis)
        assertTrue(mapped.isApproximate)
    }
}
