package com.example.shine.feature.alarm

import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.model.Alarm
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
import java.time.DayOfWeek
import com.example.shine.core.common.R as CommonR

@OptIn(ExperimentalCoroutinesApi::class)
class AlarmViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val alarmRepository = FakeAlarmRepository(
        initialAlarms = listOf(
            testAlarm(id = "alarm-1", hour = 7, minute = 30, label = "Standup", isEnabled = true),
        ),
    )

    private fun createViewModel() = AlarmViewModel(alarmRepository = alarmRepository)

    @Test
    fun alarmsInRepository_onInit_areExposedInUiState() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(1, state.alarms.size)
        assertEquals("Standup", state.alarms.first().label)
    }

    @Test
    fun newAlarm_whenSaved_trimsLabelAndEnablesAlarm() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.saveAlarm(
            Alarm(
                id = "alarm-2",
                hour = 8,
                minute = 20,
                label = "  Gym  ",
                isEnabled = false,
                repeatDays = setOf(DayOfWeek.FRIDAY),
            ),
        )

        val state = viewModel.uiState.value
        assertEquals(2, state.alarms.size)
        val created = state.alarms.first { it.id == "alarm-2" }
        assertEquals(8, created.hour)
        assertEquals(20, created.minute)
        assertEquals("Gym", created.label)
        assertEquals(setOf(DayOfWeek.FRIDAY), created.repeatDays)
        assertTrue(created.isEnabled)
    }

    @Test
    fun existingAlarm_whenSaved_updatesAlarmInUiState() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val existing = viewModel.uiState.value.alarms.first()
        viewModel.saveAlarm(existing.copy(hour = 9, minute = 0, label = "Retro"))

        val state = viewModel.uiState.value
        assertEquals(1, state.alarms.size)
        assertEquals(9, state.alarms.first().hour)
        assertEquals("Retro", state.alarms.first().label)
    }

    @Test
    fun existingAlarm_whenToggled_updatesEnabledState() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.toggleAlarm("alarm-1", isEnabled = false)
        assertFalse(viewModel.uiState.value.alarms.first().isEnabled)

        viewModel.toggleAlarm("alarm-1", isEnabled = true)
        assertTrue(viewModel.uiState.value.alarms.first().isEnabled)
    }

    @Test
    fun existingAlarm_whenDeleted_removesAlarmFromUiState() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.deleteAlarm("alarm-1")

        assertTrue(viewModel.uiState.value.alarms.isEmpty())
    }

    @Test
    fun saveAlarm_whenFailsWithMessage_exposesRawMessageUntilCleared() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }
        alarmRepository.nextError = IllegalStateException("Disk full")

        viewModel.saveAlarm(testAlarm(id = "alarm-2", hour = 6, minute = 0))
        assertEquals(UiText.Raw("Disk full"), viewModel.uiState.value.message)

        viewModel.clearMessage()
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun saveAlarm_whenFailsWithoutMessage_exposesUnknownErrorResource() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }
        alarmRepository.nextError = IllegalStateException()

        viewModel.saveAlarm(testAlarm(id = "alarm-2", hour = 6, minute = 0))

        assertEquals(UiText.Resource(CommonR.string.error_unknown), viewModel.uiState.value.message)
    }

    @Test
    fun toggleAlarm_whenFailsWithAppException_mapsViaAppExceptionToUiText() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }
        alarmRepository.nextError = AppException(AppErrorEnum.SERVER)

        viewModel.toggleAlarm("alarm-1", isEnabled = false)

        assertEquals(UiText.Resource(CommonR.string.error_server), viewModel.uiState.value.message)
    }

    @Test
    fun deleteAlarm_whenFailsWithoutMessage_exposesUnknownErrorResource() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }
        alarmRepository.nextError = IllegalStateException()

        viewModel.deleteAlarm("alarm-1")

        assertEquals(UiText.Resource(CommonR.string.error_unknown), viewModel.uiState.value.message)
    }

    @Test
    fun exactAlarmPermission_whenRefreshed_updatesUiStateFromRepository() = runTest {
        alarmRepository.canScheduleExactAlarmsResult = false
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertFalse(viewModel.uiState.value.canScheduleExactAlarms)

        alarmRepository.canScheduleExactAlarmsResult = true
        viewModel.refreshExactAlarmPermission()

        assertTrue(viewModel.uiState.value.canScheduleExactAlarms)
    }
}
