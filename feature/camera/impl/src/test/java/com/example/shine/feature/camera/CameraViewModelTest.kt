package com.example.shine.feature.camera

import com.example.shine.core.testing.rules.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class CameraViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)

    private lateinit var viewModel: CameraViewModel

    @Before
    fun setUp() {
        viewModel = CameraViewModel(testDispatcher)
    }

    @Test
    fun uiState_onInit_usesDefaultPhotoModeAndBackLens() = runTest(testDispatcher) {
        val state = viewModel.uiState.value
        assertEquals(CameraCaptureMode.PHOTO, state.captureMode)
        assertEquals(CameraLens.BACK, state.currentLens)
        assertFalse(state.isRecording)
        assertEquals(0, state.recordingDurationSeconds)
    }

    @Test
    fun singleModeAllowed_whenInitialized_selectsAllowedMode() = runTest(testDispatcher) {
        viewModel.initialize(
            allowedModes = setOf(CameraCaptureMode.VIDEO),
        )

        val state = viewModel.uiState.value
        assertEquals(CameraCaptureMode.VIDEO, state.captureMode)
        assertEquals(setOf(CameraCaptureMode.VIDEO), state.allowedModes)
    }

    @Test
    fun multipleModesAllowed_whenModeSelected_updatesCaptureMode() = runTest(testDispatcher) {
        viewModel.initialize(
            allowedModes = setOf(CameraCaptureMode.PHOTO, CameraCaptureMode.VIDEO),
        )

        viewModel.onModeSelected(CameraCaptureMode.VIDEO)
        assertEquals(CameraCaptureMode.VIDEO, viewModel.uiState.value.captureMode)

        viewModel.onModeSelected(CameraCaptureMode.PHOTO)
        assertEquals(CameraCaptureMode.PHOTO, viewModel.uiState.value.captureMode)
    }

    @Test
    fun availableLensesSet_whenCameraFlipped_cyclesThroughLenses() = runTest(testDispatcher) {
        viewModel.setAvailableLenses(listOf(CameraLens.BACK, CameraLens.FRONT))
        assertEquals(CameraLens.BACK, viewModel.uiState.value.currentLens)

        viewModel.onFlipCamera()
        assertEquals(CameraLens.FRONT, viewModel.uiState.value.currentLens)

        viewModel.onFlipCamera()
        assertEquals(CameraLens.BACK, viewModel.uiState.value.currentLens)
    }

    @Test
    fun recordingActive_whenModeChangedOrFlipped_ignoresActionsUntilStopped() = runTest(testDispatcher) {
        viewModel.setAvailableLenses(listOf(CameraLens.BACK, CameraLens.FRONT))
        viewModel.onModeSelected(CameraCaptureMode.VIDEO)

        viewModel.onRecordingStarted()
        runCurrent()
        assertTrue(viewModel.uiState.value.isRecording)

        viewModel.onFlipCamera()
        runCurrent()
        assertEquals(CameraLens.BACK, viewModel.uiState.value.currentLens)

        viewModel.onModeSelected(CameraCaptureMode.PHOTO)
        runCurrent()
        assertEquals(CameraCaptureMode.VIDEO, viewModel.uiState.value.captureMode)

        viewModel.onRecordingStopped()
        runCurrent()
        assertFalse(viewModel.uiState.value.isRecording)
    }

    @Test
    fun recordingStarted_overTime_incrementsDurationEverySecond() = runTest(testDispatcher) {
        viewModel.onRecordingStarted()
        runCurrent()
        assertEquals(0, viewModel.uiState.value.recordingDurationSeconds)
        assertTrue(viewModel.uiState.value.isRecording)

        advanceTimeBy(1000L.milliseconds)
        runCurrent()
        assertEquals(1, viewModel.uiState.value.recordingDurationSeconds)

        advanceTimeBy(2000L.milliseconds)
        runCurrent()
        assertEquals(3, viewModel.uiState.value.recordingDurationSeconds)

        viewModel.onRecordingStopped()
        runCurrent()
        assertFalse(viewModel.uiState.value.isRecording)
    }
}
