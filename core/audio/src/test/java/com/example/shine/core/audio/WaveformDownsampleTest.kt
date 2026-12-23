package com.example.shine.core.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveformDownsampleTest {

    @Test
    fun downsampleWaveform_whenEmpty_returnsEmptyList() {
        assertTrue(downsampleWaveform(emptyList(), targetCount = 50).isEmpty())
    }

    @Test
    fun downsampleWaveform_normalizesAndMatchesTargetCount() {
        val peaks = listOf(0, 1000, 5000, 10_000, 2000, 0)
        val result = downsampleWaveform(peaks, targetCount = 3, minAmplitude = 0.08f)

        assertEquals(3, result.size)
        assertEquals(1f, result[1], 0.001f)
        assertTrue(result.all { it in 0.08f..1f })
    }

    @Test
    fun downsampleWaveform_whenFewerPeaksThanTarget_padsSmoothly() {
        val result = downsampleWaveform(
            peaks = listOf(3_000, 10_500),
            targetCount = 6,
            minAmplitude = 0.08f,
        )

        assertEquals(6, result.size)
        assertEquals(0.5f, result.first(), 0.001f)
        assertEquals(1f, result.last(), 0.001f)
    }

    @Test
    fun downsampleWaveform_whenSilentBackgroundNoise_staysAtMinAmplitude() {
        val silentPeaks = listOf(10, 45, 120, 350, 200, 80, 490)
        val result = downsampleWaveform(silentPeaks, targetCount = 5, minAmplitude = 0.08f)

        assertEquals(5, result.size)
        assertTrue(result.all { it == 0.08f })
    }
}
