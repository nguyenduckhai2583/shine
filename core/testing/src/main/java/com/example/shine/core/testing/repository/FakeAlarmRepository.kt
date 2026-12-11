package com.example.shine.core.testing.repository

import com.example.shine.core.data.repository.AlarmRepository
import com.example.shine.core.model.Alarm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeAlarmRepository(
    initialAlarms: List<Alarm> = emptyList(),
) : AlarmRepository {

    private val alarmsFlow = MutableStateFlow(
        initialAlarms.associateBy(Alarm::id),
    )
    private val ringingAlarmIdFlow = MutableStateFlow<String?>(null)

    var canScheduleExactAlarmsResult: Boolean = true
    var nextError: Throwable? = null
    var rescheduleCalls: Int = 0
        private set
    var cancelAllCalls: Int = 0
        private set
    val snoozedAlarmIds = mutableListOf<Pair<String, Int>>()

    override fun canScheduleExactAlarms(): Boolean = canScheduleExactAlarmsResult

    override fun observeAlarms(): Flow<List<Alarm>> =
        alarmsFlow.map { map ->
            map.values.sortedWith(compareBy(Alarm::hour, Alarm::minute, Alarm::id))
        }

    override fun observeRingingAlarmId(): StateFlow<String?> = ringingAlarmIdFlow.asStateFlow()

    override fun markAlarmRinging(alarmId: String) {
        ringingAlarmIdFlow.value = alarmId
    }

    override fun clearAlarmRinging(alarmId: String) {
        ringingAlarmIdFlow.compareAndSet(alarmId, null)
    }

    override suspend fun getAlarmById(id: String): Alarm? = alarmsFlow.value[id]

    override suspend fun saveAlarm(alarm: Alarm): Result<Alarm> {
        nextError?.let {
            nextError = null
            return Result.failure(it)
        }
        alarmsFlow.update { it + (alarm.id to alarm) }
        return Result.success(alarm)
    }

    override suspend fun toggleAlarm(id: String, isEnabled: Boolean): Result<Unit> {
        nextError?.let {
            nextError = null
            return Result.failure(it)
        }
        val existing = alarmsFlow.value[id]
            ?: return Result.failure(IllegalArgumentException("Alarm $id not found"))
        alarmsFlow.update { it + (id to existing.copy(isEnabled = isEnabled)) }
        return Result.success(Unit)
    }

    override suspend fun deleteAlarm(id: String): Result<Unit> {
        nextError?.let {
            nextError = null
            return Result.failure(it)
        }
        alarmsFlow.update { it - id }
        return Result.success(Unit)
    }

    override suspend fun rescheduleAllEnabledAlarms() {
        rescheduleCalls++
    }

    override suspend fun handleAlarmTriggered(alarmId: String, isSnooze: Boolean): Alarm? {
        val alarm = alarmsFlow.value[alarmId] ?: return null
        if (!isSnooze && !alarm.isRepeating) {
            alarmsFlow.update { it + (alarmId to alarm.copy(isEnabled = false)) }
        }
        return alarm
    }

    override suspend fun snoozeAlarm(alarmId: String, snoozeMinutes: Int) {
        snoozedAlarmIds += alarmId to snoozeMinutes
    }

    override suspend fun cancelAllScheduledAlarms() {
        cancelAllCalls++
    }
}
