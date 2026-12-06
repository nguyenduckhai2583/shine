package com.example.shine.core.data.testdoubles

import com.example.shine.core.data.alarm.AlarmScheduler
import com.example.shine.core.model.Alarm

class FakeAlarmScheduler : AlarmScheduler {

    var canScheduleExactAlarmsResult: Boolean = true
    val scheduledAlarms = mutableListOf<Alarm>()
    val scheduledSnoozes = mutableListOf<Pair<Alarm, Int>>()
    val cancelledAlarmIds = mutableListOf<String>()

    override fun canScheduleExactAlarms(): Boolean = canScheduleExactAlarmsResult

    override fun schedule(alarm: Alarm) {
        scheduledAlarms += alarm
    }

    override fun scheduleSnooze(alarm: Alarm, snoozeMinutes: Int) {
        scheduledSnoozes += alarm to snoozeMinutes
    }

    override fun cancel(alarmId: String) {
        cancelledAlarmIds += alarmId
    }
}
