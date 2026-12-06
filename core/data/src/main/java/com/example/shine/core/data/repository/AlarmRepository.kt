package com.example.shine.core.data.repository

import com.example.shine.core.data.alarm.AlarmScheduler
import com.example.shine.core.model.Alarm
import kotlinx.coroutines.flow.Flow

interface AlarmRepository {
    fun canScheduleExactAlarms(): Boolean
    fun observeAlarms(): Flow<List<Alarm>>
    suspend fun getAlarmById(id: String): Alarm?
    suspend fun saveAlarm(alarm: Alarm): Result<Alarm>
    suspend fun toggleAlarm(id: String, isEnabled: Boolean): Result<Unit>
    suspend fun deleteAlarm(id: String): Result<Unit>
    suspend fun rescheduleAllEnabledAlarms()
    suspend fun handleAlarmTriggered(alarmId: String, isSnooze: Boolean): Alarm?
    suspend fun snoozeAlarm(alarmId: String, snoozeMinutes: Int = AlarmScheduler.DEFAULT_SNOOZE_MINUTES)
    suspend fun cancelAllScheduledAlarms()
}
