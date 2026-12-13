package com.example.shine.alarm

import com.example.shine.alarm.model.AlarmSchedule
import java.time.ZonedDateTime

object AlarmTimeCalculator {

    fun calculateNextTriggerMillis(
        schedule: AlarmSchedule,
        now: ZonedDateTime = ZonedDateTime.now(),
    ): Long {
        require(schedule.hour in (0..23)) { "Alarm hour must be in 0..23, was ${schedule.hour}" }
        require(schedule.minute in (0..59)) { "Alarm minute must be in 0..59, was ${schedule.minute}" }

        if (schedule.repeatDays.isEmpty()) {
            val todayCandidate = now.toLocalDate()
                .atTime(schedule.hour, schedule.minute)
                .atZone(now.zone)
            val target = if (todayCandidate.isAfter(now)) {
                todayCandidate
            } else {
                now.toLocalDate()
                    .plusDays(1)
                    .atTime(schedule.hour, schedule.minute)
                    .atZone(now.zone)
            }
            return target.toInstant().toEpochMilli()
        }

        for (offset in 0L..7L) {
            val candidate = now.toLocalDate()
                .plusDays(offset)
                .atTime(schedule.hour, schedule.minute)
                .atZone(now.zone)
            if ((candidate.dayOfWeek in schedule.repeatDays) && candidate.isAfter(now)) {
                return candidate.toInstant().toEpochMilli()
            }
        }

        error("Could not compute next trigger time for repeating alarm $schedule")
    }

    fun calculateSnoozeTriggerMillis(
        nowMillis: Long = System.currentTimeMillis(),
        snoozeMinutes: Int = AlarmScheduler.DEFAULT_SNOOZE_MINUTES,
    ): Long {
        require(snoozeMinutes > 0) { "snoozeMinutes must be positive, was $snoozeMinutes" }
        return nowMillis + (snoozeMinutes * 60_000L)
    }
}
