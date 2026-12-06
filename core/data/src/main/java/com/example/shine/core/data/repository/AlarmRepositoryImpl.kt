package com.example.shine.core.data.repository

import com.example.shine.core.common.util.suspendRunCatching
import com.example.shine.core.data.alarm.AlarmScheduler
import com.example.shine.core.database.dao.AlarmDao
import com.example.shine.core.database.entity.toDomain
import com.example.shine.core.database.entity.toEntity
import com.example.shine.core.model.Alarm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmRepositoryImpl @Inject constructor(
    private val alarmDao: AlarmDao,
    private val alarmScheduler: AlarmScheduler,
) : AlarmRepository {

    override fun canScheduleExactAlarms(): Boolean =
        alarmScheduler.canScheduleExactAlarms()

    override fun observeAlarms(): Flow<List<Alarm>> =
        alarmDao.observeAllAlarms().map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun getAlarmById(id: String): Alarm? =
        alarmDao.getAlarmById(id)?.toDomain()

    override suspend fun saveAlarm(alarm: Alarm): Result<Alarm> = suspendRunCatching {
        alarmDao.upsertAlarm(alarm.toEntity())
        alarmScheduler.cancel(alarm.id)
        if (alarm.isEnabled) {
            alarmScheduler.schedule(alarm)
        }
        alarm
    }

    override suspend fun toggleAlarm(id: String, isEnabled: Boolean): Result<Unit> = suspendRunCatching {
        val existing = alarmDao.getAlarmById(id)?.toDomain()
            ?: throw IllegalArgumentException("Alarm not found for id=$id")
        alarmDao.updateEnabled(id, isEnabled)
        if (isEnabled) {
            alarmScheduler.schedule(existing.copy(isEnabled = true))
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
            alarmScheduler.schedule(entity.toDomain())
        }
    }

    override suspend fun handleAlarmTriggered(alarmId: String, isSnooze: Boolean): Alarm? {
        val alarm = alarmDao.getAlarmById(alarmId)?.toDomain() ?: return null
        if (!isSnooze) {
            if (alarm.isRepeating) {
                alarmScheduler.schedule(alarm)
            } else {
                alarmDao.updateEnabled(alarm.id, false)
            }
        }
        return alarm
    }

    override suspend fun snoozeAlarm(alarmId: String, snoozeMinutes: Int) {
        val alarm = alarmDao.getAlarmById(alarmId)?.toDomain() ?: return
        alarmScheduler.scheduleSnooze(alarm, snoozeMinutes)
    }

    override suspend fun cancelAllScheduledAlarms() {
        alarmDao.getAllAlarms().forEach { entity ->
            alarmScheduler.cancel(entity.id)
        }
    }
}
