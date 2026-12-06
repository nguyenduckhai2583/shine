package com.example.shine.core.data.alarm

import com.example.shine.core.model.Alarm

interface AlarmScheduler {
    fun canScheduleExactAlarms(): Boolean
    fun schedule(alarm: Alarm)
    fun scheduleSnooze(alarm: Alarm, snoozeMinutes: Int = DEFAULT_SNOOZE_MINUTES)
    fun cancel(alarmId: String)

    companion object {
        const val DEFAULT_SNOOZE_MINUTES = 5
    }
}
