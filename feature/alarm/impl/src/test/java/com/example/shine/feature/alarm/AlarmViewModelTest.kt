package com.example.shine.feature.alarm

import app.cash.turbine.test
import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.model.Alarm
import com.example.shine.core.testing.data.testAlarm
import com.example.shine.core.testing.repository.FakeAlarmRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import com.example.shine.core.common.R as CommonR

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
    fun init_observesAlarmsFromRepository() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            val state = awaitItem()
            assertFalse(state.isLoading)
            assertEquals(1, state.alarms.size)
            assertEquals("Standup", state.alarms.first().label)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun saveAlarm_createsNewAlarmWithTrimmedLabel() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            awaitItem()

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

            val updatedState = awaitItem()
            assertEquals(2, updatedState.alarms.size)
            val created = updatedState.alarms.first { it.id == "alarm-2" }
            assertEquals(8, created.hour)
            assertEquals(20, created.minute)
            assertEquals("Gym", created.label)
            assertEquals(setOf(DayOfWeek.FRIDAY), created.repeatDays)
            assertTrue(created.isEnabled)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun saveAlarm_updatesExistingAlarm() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            val initial = awaitItem()
            val existing = initial.alarms.first()

            viewModel.saveAlarm(
                existing.copy(hour = 9, minute = 0, label = "Retro"),
            )

            val updated = awaitItem()
            assertEquals(1, updated.alarms.size)
            assertEquals(9, updated.alarms.first().hour)
            assertEquals("Retro", updated.alarms.first().label)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun toggleAlarm_updatesEnabledState() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            awaitItem()

            viewModel.toggleAlarm("alarm-1", isEnabled = false)
            val disabledState = awaitItem()
            assertFalse(disabledState.alarms.first().isEnabled)

            viewModel.toggleAlarm("alarm-1", isEnabled = true)
            val enabledState = awaitItem()
            assertTrue(enabledState.alarms.first().isEnabled)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deleteAlarm_removesAlarm() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            awaitItem()

            viewModel.deleteAlarm("alarm-1")
            val afterDelete = awaitItem()
            assertTrue(afterDelete.alarms.isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun saveAlarmFailure_emitsRawMessageAndClearMessageClearsIt() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            awaitItem()
            alarmRepository.nextError = IllegalStateException("Disk full")

            viewModel.saveAlarm(testAlarm(id = "alarm-2", hour = 6, minute = 0))

            val errorState = awaitItem()
            assertEquals(UiText.Raw("Disk full"), errorState.message)

            viewModel.clearMessage()
            assertNull(awaitItem().message)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun saveAlarmFailureWithoutMessage_emitsUnknownErrorResource() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            awaitItem()
            alarmRepository.nextError = IllegalStateException()

            viewModel.saveAlarm(testAlarm(id = "alarm-2", hour = 6, minute = 0))

            val errorState = awaitItem()
            assertEquals(UiText.Resource(CommonR.string.error_unknown), errorState.message)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun toggleAlarmFailureWithAppException_mapsViaAppExceptionToUiText() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            awaitItem()
            alarmRepository.nextError = AppException(AppErrorEnum.SERVER)

            viewModel.toggleAlarm("alarm-1", isEnabled = false)

            val errorState = awaitItem()
            assertEquals(UiText.Resource(CommonR.string.error_server), errorState.message)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deleteAlarmFailureWithoutMessage_emitsUnknownErrorResource() = runTest {
        val viewModel = createViewModel()
        viewModel.uiState.test {
            awaitItem()
            alarmRepository.nextError = IllegalStateException()

            viewModel.deleteAlarm("alarm-1")

            val errorState = awaitItem()
            assertEquals(UiText.Resource(CommonR.string.error_unknown), errorState.message)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun refreshExactAlarmPermission_updatesUiStateFromRepository() = runTest {
        alarmRepository.canScheduleExactAlarmsResult = false
        val viewModel = createViewModel()

        viewModel.uiState.test {
            val initial = awaitItem()
            assertFalse(initial.canScheduleExactAlarms)

            alarmRepository.canScheduleExactAlarmsResult = true
            viewModel.refreshExactAlarmPermission()

            val updated = awaitItem()
            assertTrue(updated.canScheduleExactAlarms)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
