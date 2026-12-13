package com.example.shine.alarm

import com.example.shine.alarm.model.AlarmSchedule
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmTimeCalculatorTest {

    private val zone = ZoneId.of("UTC")

    @Test
    fun oneTimeAlarm_laterToday_triggersToday() {
        // 2026-12-01 is a Tuesday
        val now = ZonedDateTime.of(2026, 12, 1, 8, 0, 0, 0, zone)
        val schedule = AlarmSchedule(id = "alarm-1", hour = 9, minute = 30)

        val triggerMillis = AlarmTimeCalculator.calculateNextTriggerMillis(schedule, now)
        val expectedMillis = ZonedDateTime.of(2026, 12, 1, 9, 30, 0, 0, zone)
            .toInstant().toEpochMilli()

        assertEquals(expectedMillis, triggerMillis)
    }

    @Test
    fun oneTimeAlarm_earlierOrExactSameTime_triggersTomorrow() {
        val now = ZonedDateTime.of(2026, 12, 1, 9, 30, 0, 0, zone)
        val schedule = AlarmSchedule(id = "alarm-1", hour = 9, minute = 30)

        val triggerMillis = AlarmTimeCalculator.calculateNextTriggerMillis(schedule, now)
        val expectedMillis = ZonedDateTime.of(2026, 12, 2, 9, 30, 0, 0, zone)
            .toInstant().toEpochMilli()

        assertEquals(expectedMillis, triggerMillis)
    }

    @Test
    fun repeatingAlarm_sameDayStillInFuture_triggersToday() {
        // 2026-12-01 is Tuesday
        val now = ZonedDateTime.of(2026, 12, 1, 7, 0, 0, 0, zone)
        val schedule = AlarmSchedule(
            id = "alarm-1",
            hour = 8,
            minute = 15,
            repeatDays = setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY),
        )

        val triggerMillis = AlarmTimeCalculator.calculateNextTriggerMillis(schedule, now)
        val expectedMillis = ZonedDateTime.of(2026, 12, 1, 8, 15, 0, 0, zone)
            .toInstant().toEpochMilli()

        assertEquals(expectedMillis, triggerMillis)
    }

    @Test
    fun repeatingAlarm_sameDayPassed_triggersNextMatchingDay() {
        // 2026-12-01 is Tuesday; Friday is 2026-12-04
        val now = ZonedDateTime.of(2026, 12, 1, 9, 0, 0, 0, zone)
        val schedule = AlarmSchedule(
            id = "alarm-1",
            hour = 8,
            minute = 15,
            repeatDays = setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY),
        )

        val triggerMillis = AlarmTimeCalculator.calculateNextTriggerMillis(schedule, now)
        val expectedMillis = ZonedDateTime.of(2026, 12, 4, 8, 15, 0, 0, zone)
            .toInstant().toEpochMilli()

        assertEquals(expectedMillis, triggerMillis)
    }

    @Test
    fun repeatingAlarm_onlySameDayPassed_wrapsNextWeek() {
        // 2026-12-01 is Tuesday; next Tuesday is 2026-12-08
        val now = ZonedDateTime.of(2026, 12, 1, 10, 0, 0, 0, zone)
        val schedule = AlarmSchedule(
            id = "alarm-1",
            hour = 8,
            minute = 0,
            repeatDays = setOf(DayOfWeek.TUESDAY),
        )

        val triggerMillis = AlarmTimeCalculator.calculateNextTriggerMillis(schedule, now)
        val expectedMillis = ZonedDateTime.of(2026, 12, 8, 8, 0, 0, 0, zone)
            .toInstant().toEpochMilli()

        assertEquals(expectedMillis, triggerMillis)
    }

    @Test
    fun calculateSnoozeTriggerMillis_addsMinutes() {
        val nowMillis = 1_700_000_000_000L
        val actualMillis = AlarmTimeCalculator.calculateSnoozeTriggerMillis(nowMillis, snoozeMinutes = 5)
        assertEquals(1_700_000_300_000L, actualMillis)
    }

    @Test(expected = IllegalArgumentException::class)
    fun calculateNextTriggerMillis_invalidHour_throws() {
        val now = ZonedDateTime.of(2026, 12, 1, 8, 0, 0, 0, zone)
        AlarmTimeCalculator.calculateNextTriggerMillis(
            schedule = AlarmSchedule(id = "alarm-bad-hour", hour = 24, minute = 0),
            now = now,
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun calculateNextTriggerMillis_invalidMinute_throws() {
        val now = ZonedDateTime.of(2026, 12, 1, 8, 0, 0, 0, zone)
        AlarmTimeCalculator.calculateNextTriggerMillis(
            schedule = AlarmSchedule(id = "alarm-bad-minute", hour = 8, minute = 60),
            now = now,
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun calculateSnoozeTriggerMillis_nonPositiveMinutes_throws() {
        AlarmTimeCalculator.calculateSnoozeTriggerMillis(1_700_000_000_000L, snoozeMinutes = 0)
    }

    @Test
    fun oneTimeAlarm_acrossDstSpringForward_usesLocalWallClockTime() {
        // America/New_York springs forward on 2026-03-08 at 02:00 -> 03:00
        val nyZone = ZoneId.of("America/New_York")
        val now = ZonedDateTime.of(2026, 3, 7, 23, 0, 0, 0, nyZone)
        val schedule = AlarmSchedule(id = "alarm-dst", hour = 7, minute = 0)

        val triggerMillis = AlarmTimeCalculator.calculateNextTriggerMillis(schedule, now)
        val expectedMillis = ZonedDateTime.of(2026, 3, 8, 7, 0, 0, 0, nyZone)
            .toInstant().toEpochMilli()

        assertEquals(expectedMillis, triggerMillis)
    }
}
