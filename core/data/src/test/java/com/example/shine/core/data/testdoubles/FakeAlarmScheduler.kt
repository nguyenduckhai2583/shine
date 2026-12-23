package com.example.shine.core.data.testdoubles

import com.example.shine.alarm.AlarmScheduler
import com.example.shine.alarm.model.AlarmSchedule

class FakeAlarmScheduler : AlarmScheduler {

    var canScheduleExactAlarmsResult: Boolean = true
    var cancelError: Throwable? = null
    val scheduledAlarms = mutableListOf<AlarmSchedule>()
    val scheduledSnoozes = mutableListOf<Pair<String, Int>>()
    val cancelledAlarmIds = mutableListOf<String>()

    override fun canScheduleExactAlarms(): Boolean = canScheduleExactAlarmsResult

    override fun schedule(schedule: AlarmSchedule) {
        scheduledAlarms += schedule
    }

    override fun scheduleSnooze(alarmId: String, snoozeMinutes: Int) {
        scheduledSnoozes += alarmId to snoozeMinutes
    }

    override fun cancel(alarmId: String) {
        cancelError?.let { throw it }
        cancelledAlarmIds += alarmId
    }
}
