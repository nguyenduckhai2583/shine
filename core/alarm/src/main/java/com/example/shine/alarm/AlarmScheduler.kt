package com.example.shine.alarm

import com.example.shine.alarm.model.AlarmSchedule

interface AlarmScheduler {
    fun canScheduleExactAlarms(): Boolean
    fun schedule(schedule: AlarmSchedule)
    fun scheduleSnooze(alarmId: String, snoozeMinutes: Int = DEFAULT_SNOOZE_MINUTES)
    fun cancel(alarmId: String)

    companion object {
        const val DEFAULT_SNOOZE_MINUTES = 5
    }
}
