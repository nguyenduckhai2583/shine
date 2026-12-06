package com.example.shine.alarm

import app.cash.turbine.test
import com.example.shine.core.testing.data.testAlarm
import com.example.shine.core.testing.repository.FakeAlarmRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlinx.coroutines.test.runTest

class AlarmRingingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun initialState_isLoading() {
        val viewModel = AlarmRingingViewModel(FakeAlarmRepository())

        val state = viewModel.uiState.value

        assertTrue(state.isLoading)
        assertNull(state.alarm)
        assertFalse(state.isAlarmMissing)
    }

    @Test
    fun loadAlarm_existingAlarm_exposesAlarm() = runTest {
        val alarm = testAlarm(id = "a-1", hour = 6, minute = 45, label = "Wake up")
        val viewModel = AlarmRingingViewModel(FakeAlarmRepository(listOf(alarm)))

        viewModel.uiState.test {
            viewModel.loadAlarm("a-1")

            val state = expectMostRecentItem()
            assertFalse(state.isLoading)
            assertEquals(alarm, state.alarm)
            assertFalse(state.isAlarmMissing)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun loadAlarm_oneTimeAlarmAlreadyDisabledByTrigger_stillExposed() = runTest {
        val alarm = testAlarm(id = "a-2", isEnabled = false)
        val viewModel = AlarmRingingViewModel(FakeAlarmRepository(listOf(alarm)))

        viewModel.loadAlarm("a-2")

        assertEquals(alarm, viewModel.uiState.value.alarm)
    }

    @Test
    fun loadAlarm_unknownId_marksAlarmMissing() = runTest {
        val viewModel = AlarmRingingViewModel(FakeAlarmRepository())

        viewModel.loadAlarm("missing")

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.alarm)
        assertTrue(state.isAlarmMissing)
    }

    @Test
    fun loadAlarm_blankId_marksAlarmMissing() = runTest {
        val viewModel = AlarmRingingViewModel(FakeAlarmRepository(listOf(testAlarm())))

        viewModel.loadAlarm("")

        assertTrue(viewModel.uiState.value.isAlarmMissing)
    }

    @Test
    fun loadAlarm_differentId_replacesPreviousAlarm() = runTest {
        val first = testAlarm(id = "a-1", label = "First")
        val second = testAlarm(id = "a-2", label = "Second")
        val viewModel = AlarmRingingViewModel(FakeAlarmRepository(listOf(first, second)))

        viewModel.loadAlarm("a-1")
        assertEquals(first, viewModel.uiState.value.alarm)

        viewModel.loadAlarm("a-2")
        assertEquals(second, viewModel.uiState.value.alarm)
    }

    @Test
    fun loadAlarm_sameIdTwice_doesNotReload() = runTest {
        val repository = FakeAlarmRepository(listOf(testAlarm(id = "a-1")))
        val viewModel = AlarmRingingViewModel(repository)

        viewModel.loadAlarm("a-1")
        repository.deleteAlarm("a-1")
        viewModel.loadAlarm("a-1")

        // The second call is ignored, so the already loaded alarm is kept.
        assertEquals("a-1", viewModel.uiState.value.alarm?.id)
    }
}
