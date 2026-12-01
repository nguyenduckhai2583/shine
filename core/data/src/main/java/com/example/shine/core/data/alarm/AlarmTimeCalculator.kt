package com.example.shine.core.data.alarm

import com.example.shine.core.model.Alarm
import java.time.ZonedDateTime

object AlarmTimeCalculator {

    fun calculateNextTriggerMillis(
        alarm: Alarm,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): Long {
        require(alarm.hour in 0..23) { "Alarm hour must be in 0..23, was ${alarm.hour}" }
        require(alarm.minute in 0..59) { "Alarm minute must be in 0..59, was ${alarm.minute}" }

        if (alarm.repeatDays.isEmpty()) {
            val todayCandidate = now.toLocalDate()
                .atTime(alarm.hour, alarm.minute)
                .atZone(now.zone)
            val target = if (todayCandidate.isAfter(now)) {
                todayCandidate
            } else {
                now.toLocalDate()
                    .plusDays(1)
                    .atTime(alarm.hour, alarm.minute)
                    .atZone(now.zone)
            }
            return target.toInstant().toEpochMilli()
        }

        for (offset in 0L..7L) {
            val candidate = now.toLocalDate()
                .plusDays(offset)
                .atTime(alarm.hour, alarm.minute)
                .atZone(now.zone)
            if (candidate.dayOfWeek in alarm.repeatDays && candidate.isAfter(now)) {
                return candidate.toInstant().toEpochMilli()
            }
        }

        error("Could not compute next trigger time for repeating alarm $alarm")
    }

    fun calculateSnoozeTriggerMillis(
        nowMillis: Long = System.currentTimeMillis(),
        snoozeMinutes: Int = AlarmScheduler.DEFAULT_SNOOZE_MINUTES,
    ): Long {
        require(snoozeMinutes > 0) { "snoozeMinutes must be positive, was $snoozeMinutes" }
        return nowMillis + snoozeMinutes * 60_000L
    }
}
