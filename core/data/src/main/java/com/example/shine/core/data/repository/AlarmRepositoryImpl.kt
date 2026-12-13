package com.example.shine.core.data.repository

import com.example.shine.alarm.AlarmScheduler
import com.example.shine.alarm.model.AlarmSchedule
import com.example.shine.core.common.util.suspendRunCatching
import com.example.shine.core.database.dao.AlarmDao
import com.example.shine.core.database.entity.toDomain
import com.example.shine.core.database.entity.toEntity
import com.example.shine.core.model.Alarm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmRepositoryImpl @Inject constructor(
    private val alarmDao: AlarmDao,
    private val alarmScheduler: AlarmScheduler,
) : AlarmRepository {

    private val ringingAlarmId = MutableStateFlow<String?>(null)

    override fun canScheduleExactAlarms(): Boolean =
        alarmScheduler.canScheduleExactAlarms()

    override fun observeAlarms(): Flow<List<Alarm>> =
        alarmDao.observeAllAlarms().map { entities ->
            entities.map { it.toDomain() }
        }

    override fun observeRingingAlarmId(): StateFlow<String?> = ringingAlarmId.asStateFlow()

    override fun markAlarmRinging(alarmId: String) {
        ringingAlarmId.value = alarmId
    }

    override fun clearAlarmRinging(alarmId: String) {
        ringingAlarmId.compareAndSet(alarmId, null)
    }

    override suspend fun getAlarmById(id: String): Alarm? =
        alarmDao.getAlarmById(id)?.toDomain()

    override suspend fun saveAlarm(alarm: Alarm): Result<Alarm> = suspendRunCatching {
        alarmDao.upsertAlarm(alarm.toEntity())
        alarmScheduler.cancel(alarm.id)
        if (alarm.isEnabled) {
            alarmScheduler.schedule(
                AlarmSchedule(
                    id = alarm.id,
                    hour = alarm.hour,
                    minute = alarm.minute,
                    repeatDays = alarm.repeatDays,
                ),
            )
        }
        alarm
    }

    override suspend fun toggleAlarm(id: String, isEnabled: Boolean): Result<Unit> = suspendRunCatching {
        val existing = alarmDao.getAlarmById(id)?.toDomain()
            ?: throw IllegalArgumentException("Alarm not found for id=$id")
        alarmDao.updateEnabled(id, isEnabled)
        if (isEnabled) {
            alarmScheduler.schedule(
                AlarmSchedule(
                    id = existing.id,
                    hour = existing.hour,
                    minute = existing.minute,
                    repeatDays = existing.repeatDays,
                ),
            )
        } else {
            alarmScheduler.cancel(id)
        }
    }

    override suspend fun deleteAlarm(id: String): Result<Unit> = suspendRunCatching {
        alarmScheduler.cancel(id)
        alarmDao.deleteAlarmById(id)
    }

    override suspend fun rescheduleAllEnabledAlarms() {
        alarmDao.getEnabledAlarms().forEach { entity ->
            val alarm = entity.toDomain()
            alarmScheduler.schedule(
                AlarmSchedule(
                    id = alarm.id,
                    hour = alarm.hour,
                    minute = alarm.minute,
                    repeatDays = alarm.repeatDays,
                ),
            )
        }
    }

    override suspend fun handleAlarmTriggered(alarmId: String, isSnooze: Boolean): Alarm? {
        val alarm = alarmDao.getAlarmById(alarmId)?.toDomain() ?: return null
        if (!isSnooze) {
            if (alarm.isRepeating) {
                alarmScheduler.schedule(
                    AlarmSchedule(
                        id = alarm.id,
                        hour = alarm.hour,
                        minute = alarm.minute,
                        repeatDays = alarm.repeatDays,
                    ),
                )
            } else {
                alarmDao.updateEnabled(alarm.id, isEnabled = false)
            }
        }
        return alarm
    }

    override suspend fun snoozeAlarm(alarmId: String, snoozeMinutes: Int) {
        val alarm = alarmDao.getAlarmById(alarmId)?.toDomain() ?: return
        alarmScheduler.scheduleSnooze(alarm.id, snoozeMinutes)
    }

    override suspend fun cancelAllScheduledAlarms() {
        alarmDao.getAllAlarms().forEach { (id) ->
            alarmScheduler.cancel(id)
        }
    }
}
