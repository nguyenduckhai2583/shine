package com.example.shine.feature.alarm.ringing

import com.example.shine.core.testing.data.testAlarm
import com.example.shine.core.testing.repository.FakeAlarmRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlarmRingingViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun initialState_whileRingingActive_isLoadingAndNotClosed() {
        val repository = FakeAlarmRepository().apply { markAlarmRinging("a-1") }
        val viewModel = AlarmRingingViewModel(repository)

        val state = viewModel.uiState.value

        assertTrue(state.isLoading)
        assertNull(state.alarm)
        assertFalse(state.isRingingStopped)
        assertFalse(state.shouldClose)
    }

    @Test
    fun initialState_whenServiceNotRinging_marksShouldCloseImmediately() = runTest {
        val alarm = testAlarm(id = "a-1")
        val repository = FakeAlarmRepository(listOf(alarm))
        val viewModel = AlarmRingingViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.loadAlarm("a-1")

        val state = viewModel.uiState.value
        assertTrue(state.isRingingStopped)
        assertTrue(state.shouldClose)
    }

    @Test
    fun loadAlarm_existingAlarmWhileRinging_exposesAlarm() = runTest {
        val alarm = testAlarm(id = "a-1", hour = 6, minute = 45, label = "Wake up")
        val repository = FakeAlarmRepository(listOf(alarm)).apply { markAlarmRinging("a-1") }
        val viewModel = AlarmRingingViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.loadAlarm("a-1")

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(alarm, state.alarm)
        assertFalse(state.isRingingStopped)
        assertFalse(state.shouldClose)
    }

    @Test
    fun ringingStoppedWhileDisplaying_setsShouldClose() = runTest {
        val alarm = testAlarm(id = "a-1")
        val repository = FakeAlarmRepository(listOf(alarm)).apply { markAlarmRinging("a-1") }
        val viewModel = AlarmRingingViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.loadAlarm("a-1")
        assertFalse(viewModel.uiState.value.shouldClose)

        repository.clearAlarmRinging("a-1")

        assertTrue(viewModel.uiState.value.isRingingStopped)
        assertTrue(viewModel.uiState.value.shouldClose)
    }

    @Test
    fun ringingReplacedByAnotherAlarm_doesNotPrematurelyClose() = runTest {
        val first = testAlarm(id = "a-1", label = "First")
        val second = testAlarm(id = "a-2", label = "Second")
        val repository = FakeAlarmRepository(listOf(first, second)).apply { markAlarmRinging("a-1") }
        val viewModel = AlarmRingingViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.loadAlarm("a-1")
        repository.markAlarmRinging("a-2")

        assertFalse(viewModel.uiState.value.shouldClose)

        viewModel.loadAlarm("a-2")
        assertEquals(second, viewModel.uiState.value.alarm)
        assertFalse(viewModel.uiState.value.shouldClose)
    }

    @Test
    fun loadAlarm_oneTimeAlarmAlreadyDisabledByTrigger_stillExposed() = runTest {
        val alarm = testAlarm(id = "a-2", isEnabled = false)
        val repository = FakeAlarmRepository(listOf(alarm)).apply { markAlarmRinging("a-2") }
        val viewModel = AlarmRingingViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.loadAlarm("a-2")

        assertEquals(alarm, viewModel.uiState.value.alarm)
        assertFalse(viewModel.uiState.value.shouldClose)
    }

    @Test
    fun loadAlarm_unknownId_setsShouldClose() = runTest {
        val repository = FakeAlarmRepository().apply { markAlarmRinging("missing") }
        val viewModel = AlarmRingingViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.loadAlarm("missing")

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.alarm)
        assertTrue(state.shouldClose)
    }

    @Test
    fun loadAlarm_blankId_setsShouldClose() = runTest {
        val repository = FakeAlarmRepository(listOf(testAlarm())).apply { markAlarmRinging("a-1") }
        val viewModel = AlarmRingingViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.loadAlarm("")

        assertTrue(viewModel.uiState.value.shouldClose)
    }

    @Test
    fun loadAlarm_differentId_replacesPreviousAlarm() = runTest {
        val first = testAlarm(id = "a-1", label = "First")
        val second = testAlarm(id = "a-2", label = "Second")
        val repository = FakeAlarmRepository(listOf(first, second)).apply { markAlarmRinging("a-1") }
        val viewModel = AlarmRingingViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.loadAlarm("a-1")
        assertEquals(first, viewModel.uiState.value.alarm)

        viewModel.loadAlarm("a-2")
        assertEquals(second, viewModel.uiState.value.alarm)
    }

    @Test
    fun loadAlarm_sameIdTwice_doesNotReload() = runTest {
        val repository = FakeAlarmRepository(listOf(testAlarm(id = "a-1"))).apply {
            markAlarmRinging("a-1")
        }
        val viewModel = AlarmRingingViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.loadAlarm("a-1")
        repository.deleteAlarm("a-1")
        viewModel.loadAlarm("a-1")

        // The second call is ignored, so the already loaded alarm is kept.
        assertEquals("a-1", viewModel.uiState.value.alarm?.id)
    }
}
