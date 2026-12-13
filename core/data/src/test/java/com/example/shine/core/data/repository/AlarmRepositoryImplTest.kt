package com.example.shine.core.data.repository

import com.example.shine.alarm.model.AlarmSchedule
import com.example.shine.core.data.testdoubles.FakeAlarmDao
import com.example.shine.core.data.testdoubles.FakeAlarmScheduler
import com.example.shine.core.model.Alarm
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class AlarmRepositoryImplTest {

    private val alarmDao = FakeAlarmDao()
    private val alarmScheduler = FakeAlarmScheduler()
    private val repository = AlarmRepositoryImpl(alarmDao, alarmScheduler)

    @Test
    fun saveAlarm_newEnabled_persistsAndSchedules() = runTest {
        val input = Alarm(
            id = "alarm-1",
            hour = 7,
            minute = 30,
            label = "Wake up",
            isEnabled = true,
            repeatDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
        )
        val result = repository.saveAlarm(input)

        assertTrue(result.isSuccess)
        val saved = result.getOrThrow()
        assertEquals("alarm-1", saved.id)
        assertEquals(listOf("alarm-1"), alarmScheduler.cancelledAlarmIds)
        assertEquals(
            listOf(
                AlarmSchedule(
                    id = saved.id,
                    hour = saved.hour,
                    minute = saved.minute,
                    repeatDays = saved.repeatDays,
                ),
            ),
            alarmScheduler.scheduledAlarms,
        )

        val persisted = repository.observeAlarms().first()
        assertEquals(listOf(saved), persisted)
    }

    @Test
    fun saveAlarm_editDisabled_cancelsWithoutScheduling() = runTest {
        val created = repository.saveAlarm(
            Alarm(id = "alarm-1", hour = 8, minute = 0, label = "Initial"),
        ).getOrThrow()
        alarmScheduler.scheduledAlarms.clear()
        alarmScheduler.cancelledAlarmIds.clear()

        val (_, hour, minute, _, isEnabled) = repository.saveAlarm(
            created.copy(hour = 9, minute = 15, label = "Updated", isEnabled = false),
        ).getOrThrow()

        assertEquals(listOf(created.id), alarmScheduler.cancelledAlarmIds)
        assertTrue(alarmScheduler.scheduledAlarms.isEmpty())
        assertEquals(9, hour)
        assertEquals(15, minute)
        assertFalse(isEnabled)
    }

    @Test
    fun toggleAlarm_updatesDaoAndScheduler() = runTest {
        val (alarmId) = repository.saveAlarm(Alarm(id = "alarm-1", hour = 6, minute = 45)).getOrThrow()
        alarmScheduler.scheduledAlarms.clear()
        alarmScheduler.cancelledAlarmIds.clear()

        val disableResult = repository.toggleAlarm(alarmId, isEnabled = false)
        assertTrue(disableResult.isSuccess)
        assertEquals(listOf(alarmId), alarmScheduler.cancelledAlarmIds)
        assertFalse(repository.getAlarmById(alarmId)!!.isEnabled)

        val enableResult = repository.toggleAlarm(alarmId, isEnabled = true)
        assertTrue(enableResult.isSuccess)
        assertEquals(1, alarmScheduler.scheduledAlarms.size)
        assertTrue(repository.getAlarmById(alarmId)!!.isEnabled)
    }

    @Test
    fun toggleAlarm_nonExistentId_returnsFailure() = runTest {
        val result = repository.toggleAlarm("missing-id", isEnabled = true)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        assertTrue(alarmScheduler.scheduledAlarms.isEmpty())
        assertTrue(alarmScheduler.cancelledAlarmIds.isEmpty())
    }

    @Test
    fun deleteAlarm_cancelsAndDeletes() = runTest {
        val (alarmId) = repository.saveAlarm(Alarm(id = "alarm-1", hour = 10, minute = 0)).getOrThrow()
        alarmScheduler.cancelledAlarmIds.clear()

        val deleteResult = repository.deleteAlarm(alarmId)
        assertTrue(deleteResult.isSuccess)
        assertEquals(listOf(alarmId), alarmScheduler.cancelledAlarmIds)
        assertTrue(repository.observeAlarms().first().isEmpty())
    }

    @Test
    fun rescheduleAllEnabledAlarms_onlySchedulesEnabled() = runTest {
        repository.saveAlarm(Alarm(id = "alarm-1", hour = 7, minute = 0, isEnabled = true))
        repository.saveAlarm(Alarm(id = "alarm-2", hour = 8, minute = 0, isEnabled = false))
        alarmScheduler.scheduledAlarms.clear()

        repository.rescheduleAllEnabledAlarms()

        assertEquals(1, alarmScheduler.scheduledAlarms.size)
        assertEquals(7, alarmScheduler.scheduledAlarms.first().hour)
    }

    @Test
    fun handleAlarmTriggered_oneTimeAlarm_disablesAfterFiring() = runTest {
        val (alarmId) = repository.saveAlarm(Alarm(id = "alarm-1", hour = 7, minute = 0, isEnabled = true)).getOrThrow()
        alarmScheduler.scheduledAlarms.clear()

        val triggered = repository.handleAlarmTriggered(alarmId, isSnooze = false)

        assertNotNull(triggered)
        assertFalse(repository.getAlarmById(alarmId)!!.isEnabled)
        assertTrue(alarmScheduler.scheduledAlarms.isEmpty())
    }

    @Test
    fun handleAlarmTriggered_repeatingAlarm_reschedulesNextOccurrence() = runTest {
        val saved = repository.saveAlarm(
            Alarm(
                id = "alarm-1",
                hour = 7,
                minute = 0,
                isEnabled = true,
                repeatDays = setOf(DayOfWeek.MONDAY),
            ),
        ).getOrThrow()
        alarmScheduler.scheduledAlarms.clear()

        val triggered = repository.handleAlarmTriggered(saved.id, isSnooze = false)

        assertNotNull(triggered)
        assertTrue(repository.getAlarmById(saved.id)!!.isEnabled)
        assertEquals(
            listOf(
                AlarmSchedule(
                    id = saved.id,
                    hour = saved.hour,
                    minute = saved.minute,
                    repeatDays = saved.repeatDays,
                ),
            ),
            alarmScheduler.scheduledAlarms,
        )
    }

    @Test
    fun handleAlarmTriggered_snoozeDoesNotDisableOneTimeAlarmTwiceOrReschedule() = runTest {
        val (alarmId) = repository.saveAlarm(Alarm(id = "alarm-1", hour = 7, minute = 0, isEnabled = false)).getOrThrow()
        alarmScheduler.scheduledAlarms.clear()

        val triggered = repository.handleAlarmTriggered(alarmId, isSnooze = true)

        assertNotNull(triggered)
        assertTrue(alarmScheduler.scheduledAlarms.isEmpty())
    }

    @Test
    fun snoozeAlarm_schedulesSnooze() = runTest {
        val saved = repository.saveAlarm(Alarm(id = "alarm-1", hour = 7, minute = 0)).getOrThrow()

        repository.snoozeAlarm(saved.id, snoozeMinutes = 5)

        assertEquals(listOf(saved.id to 5), alarmScheduler.scheduledSnoozes)
    }

    @Test
    fun cancelAllScheduledAlarms_cancelsEveryAlarm() = runTest {
        val (firstId) = repository.saveAlarm(Alarm(id = "alarm-1", hour = 7, minute = 0)).getOrThrow()
        val (secondId) = repository.saveAlarm(Alarm(id = "alarm-2", hour = 8, minute = 0)).getOrThrow()
        alarmScheduler.cancelledAlarmIds.clear()

        repository.cancelAllScheduledAlarms()

        assertEquals(listOf(firstId, secondId), alarmScheduler.cancelledAlarmIds)
    }

    @Test
    fun canScheduleExactAlarms_delegatesToAlarmScheduler() {
        alarmScheduler.canScheduleExactAlarmsResult = false
        assertFalse(repository.canScheduleExactAlarms())

        alarmScheduler.canScheduleExactAlarmsResult = true
        assertTrue(repository.canScheduleExactAlarms())
    }

    @Test
    fun markAndClearAlarmRinging_updatesStateAndAvoidsClearingDifferentAlarm() {
        assertNull(repository.observeRingingAlarmId().value)

        repository.markAlarmRinging("alarm-1")
        assertEquals("alarm-1", repository.observeRingingAlarmId().value)

        repository.markAlarmRinging("alarm-2")
        repository.clearAlarmRinging("alarm-1")
        assertEquals("alarm-2", repository.observeRingingAlarmId().value)

        repository.clearAlarmRinging("alarm-2")
        assertNull(repository.observeRingingAlarmId().value)
    }
}
