package com.example.shine.core.data.testdoubles

import com.example.shine.core.database.dao.AlarmDao
import com.example.shine.core.database.entity.AlarmEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeAlarmDao : AlarmDao {

    private val alarmsFlow = MutableStateFlow<Map<String, AlarmEntity>>(emptyMap())

    override fun observeAllAlarms(): Flow<List<AlarmEntity>> =
        alarmsFlow.map { map ->
            map.values.sortedWith(compareBy({ it.hour }, { it.minute }, { it.id }))
        }

    override suspend fun getAllAlarms(): List<AlarmEntity> =
        alarmsFlow.value.values.sortedWith(compareBy({ it.hour }, { it.minute }, { it.id }))

    override suspend fun getEnabledAlarms(): List<AlarmEntity> =
        getAllAlarms().filter { it.isEnabled }

    override suspend fun getAlarmById(id: String): AlarmEntity? = alarmsFlow.value[id]

    override suspend fun upsertAlarm(alarm: AlarmEntity) {
        alarmsFlow.update { it + (alarm.id to alarm) }
    }

    override suspend fun updateEnabled(id: String, isEnabled: Boolean) {
        val existing = alarmsFlow.value[id] ?: return
        alarmsFlow.update { it + (id to existing.copy(isEnabled = isEnabled)) }
    }

    override suspend fun deleteAlarmById(id: String) {
        alarmsFlow.update { it - id }
    }
}
