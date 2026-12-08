package com.example.shine.core.database.dao

import com.example.shine.core.database.entity.AlarmEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

internal class AlarmDaoTest : DatabaseTest() {

    private val alarmDao get() = db.alarmDao()

    @Test
    fun observeAllAlarms_ordersByHourAscMinuteAscIdAsc() = runTest {
        alarmDao.upsertAlarm(AlarmEntity(id = "b", hour = 8, minute = 0, label = "Standup", isEnabled = true, repeatDaysBitmask = 0))
        alarmDao.upsertAlarm(AlarmEntity(id = "a", hour = 7, minute = 30, label = "Wake up", isEnabled = true, repeatDaysBitmask = 0))
        alarmDao.upsertAlarm(AlarmEntity(id = "c", hour = 8, minute = 0, label = "Sync", isEnabled = false, repeatDaysBitmask = 0))

        val alarms = alarmDao.observeAllAlarms().first()

        assertEquals(listOf("a", "b", "c"), alarms.map { it.id })
    }

    @Test
    fun getEnabledAlarms_returnsOnlyEnabledAlarmsSorted() = runTest {
        alarmDao.upsertAlarm(AlarmEntity(id = "a1", hour = 9, minute = 0, label = "Enabled Late", isEnabled = true, repeatDaysBitmask = 0))
        alarmDao.upsertAlarm(AlarmEntity(id = "a2", hour = 6, minute = 0, label = "Disabled", isEnabled = false, repeatDaysBitmask = 0))
        alarmDao.upsertAlarm(AlarmEntity(id = "a3", hour = 7, minute = 0, label = "Enabled Early", isEnabled = true, repeatDaysBitmask = 0))

        val enabled = alarmDao.getEnabledAlarms()

        assertEquals(listOf("a3", "a1"), enabled.map { it.id })
    }

    @Test
    fun updateEnabled_updatesEnabledFlag() = runTest {
        alarmDao.upsertAlarm(AlarmEntity(id = "a1", hour = 7, minute = 0, label = "Alarm", isEnabled = true, repeatDaysBitmask = 0))

        alarmDao.updateEnabled(id = "a1", isEnabled = false)

        assertFalse(alarmDao.getAlarmById("a1")!!.isEnabled)
    }

    @Test
    fun deleteAlarmById_removesMatchingAlarm() = runTest {
        alarmDao.upsertAlarm(AlarmEntity(id = "a1", hour = 7, minute = 0, label = "Alarm", isEnabled = true, repeatDaysBitmask = 0))

        alarmDao.deleteAlarmById("a1")

        assertNull(alarmDao.getAlarmById("a1"))
    }
}
