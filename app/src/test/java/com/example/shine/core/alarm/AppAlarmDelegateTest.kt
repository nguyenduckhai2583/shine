package com.example.shine.core.alarm

import com.example.shine.core.testing.data.testAlarm
import com.example.shine.core.testing.repository.FakeAlarmRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class AppAlarmDelegateTest {

    private val alarm = testAlarm(id = "alarm-1", isEnabled = true)
    private val alarmRepository = FakeAlarmRepository(listOf(alarm))
    private val delegate = AppAlarmDelegate(alarmRepository)

    @Test
    fun onRingingStartedAndStopped_updatesRepositoryRingingState() {
        delegate.onRingingStarted("alarm-1")
        assertEquals("alarm-1", alarmRepository.observeRingingAlarmId().value)

        delegate.onRingingStopped("alarm-1")
        assertNull(alarmRepository.observeRingingAlarmId().value)
    }

    @Test
    fun onAlarmTriggered_delegatesToRepository() = runTest {
        val triggered = delegate.onAlarmTriggered("alarm-1", isSnooze = false)

        assertEquals(alarm, triggered)
        assertFalse(alarmRepository.getAlarmById("alarm-1")!!.isEnabled)
    }

    @Test
    fun snooze_delegatesToRepository() = runTest {
        delegate.snooze("alarm-1")

        assertEquals(listOf("alarm-1" to 5), alarmRepository.snoozedAlarmIds)
    }

    @Test
    fun rescheduleAll_delegatesToRepository() = runTest {
        delegate.rescheduleAll()

        assertEquals(1, alarmRepository.rescheduleCalls)
    }
}
