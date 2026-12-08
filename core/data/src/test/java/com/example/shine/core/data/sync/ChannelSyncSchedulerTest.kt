package com.example.shine.core.data.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class ChannelSyncSchedulerTest {

    @Test
    fun targetTimeBeforeNow_whenCalculatingDelay_schedulesNextDay() {
        val now = LocalDateTime.of(2026, 11, 13, 14, 30, 0, 0)

        val delayMillis = calculateDelayUntilNextChannelSync(
            targetHour = 7,
            targetMinute = 0,
            now = now,
        )

        // From 14:30 today to 07:00 tomorrow = 16h30m
        val expectedDelayMillis = TimeUnit.HOURS.toMillis(16) + TimeUnit.MINUTES.toMillis(30)
        assertEquals(expectedDelayMillis, delayMillis)
    }

    @Test
    fun targetTimeAfterNow_whenCalculatingDelay_schedulesSameDay() {
        val now = LocalDateTime.of(2026, 11, 13, 5, 0, 0, 0)

        val delayMillis = calculateDelayUntilNextChannelSync(
            targetHour = 7,
            targetMinute = 0,
            now = now,
        )

        assertEquals(TimeUnit.HOURS.toMillis(2), delayMillis)
    }

    @Test
    fun nowJustAfterTargetTime_whenCalculatingDelay_schedulesNextDay() {
        // 07:00:00.001 (1 millisecond after 07:00:00)
        val now = LocalDateTime.of(2026, 11, 13, 7, 0, 0, 1_000_000)

        val delayMillis = calculateDelayUntilNextChannelSync(
            targetHour = 7,
            targetMinute = 0,
            now = now,
        )

        assertEquals(TimeUnit.HOURS.toMillis(24) - 1, delayMillis)
    }

    @Test
    fun customHourAndMinute_whenCalculatingDelay_returnsExactMinutes() {
        val now = LocalDateTime.of(2026, 11, 13, 8, 0, 0, 0)

        val delayMillis = calculateDelayUntilNextChannelSync(
            targetHour = 8,
            targetMinute = 45,
            now = now,
        )

        assertEquals(TimeUnit.MINUTES.toMillis(45), delayMillis)
    }

    @Test
    fun invalidHour_whenCalculatingDelay_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            calculateDelayUntilNextChannelSync(targetHour = 24, targetMinute = 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            calculateDelayUntilNextChannelSync(targetHour = -1, targetMinute = 0)
        }
    }

    @Test
    fun invalidMinute_whenCalculatingDelay_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            calculateDelayUntilNextChannelSync(targetHour = 7, targetMinute = 60)
        }
        assertThrows(IllegalArgumentException::class.java) {
            calculateDelayUntilNextChannelSync(targetHour = 7, targetMinute = -1)
        }
    }
}
