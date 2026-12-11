package com.example.shine.core.alarm

import com.example.shine.alarm.AlarmEventHandler
import com.example.shine.core.data.repository.AlarmRepository
import com.example.shine.core.model.Alarm
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppAlarmEventHandler @Inject constructor(
    private val alarmRepository: AlarmRepository,
) : AlarmEventHandler {

    override fun onRingingStarted(alarmId: String) {
        alarmRepository.markAlarmRinging(alarmId)
    }

    override fun onRingingStopped(alarmId: String) {
        alarmRepository.clearAlarmRinging(alarmId)
    }

    override suspend fun onAlarmTriggered(alarmId: String, isSnooze: Boolean): Alarm? =
        alarmRepository.handleAlarmTriggered(alarmId, isSnooze)

    override suspend fun snooze(alarmId: String) {
        alarmRepository.snoozeAlarm(alarmId)
    }

    override suspend fun rescheduleAll() {
        alarmRepository.rescheduleAllEnabledAlarms()
    }
}
