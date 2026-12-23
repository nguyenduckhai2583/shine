package com.example.shine.feature.recorder

import androidx.media3.common.Player
import com.example.shine.core.audio.AudioPlayer
import com.example.shine.core.audio.AudioRecorder
import com.example.shine.core.audio.AudioWaveformExtractor
import com.example.shine.core.audio.PlaybackState
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.testing.rules.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceRecorderViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val recorder = FakeAudioRecorder()
    private val player = FakeAudioPlayer()
    private val waveformExtractor = FakeAudioWaveformExtractor()
    private val store = FakeVoiceRecordingStore()

    private fun createViewModel(): VoiceRecorderViewModel = VoiceRecorderViewModel(
        audioRecorder = recorder,
        audioPlayer = player,
        waveformExtractor = waveformExtractor,
        recordingStore = store,
        ioDispatcher = mainDispatcherRule.testDispatcher,
    )

    @Test
    fun startRecording_stopsPlaybackAndCollectsAmplitudes() = runTest {
        val existing = VoiceRecording("r1.m4a", "/tmp/r1.m4a", "REC 1", 1000L, 5000L)
        store.recordings.add(existing)
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.togglePlayback(existing)
        assertTrue(viewModel.uiState.value.playback.isPlaying)

        recorder.nextAmplitude = 0.7f
        viewModel.startRecording()
        advanceTimeBy(250L)

        assertTrue(viewModel.uiState.value.isRecording)
        assertFalse(viewModel.uiState.value.playback.isPlaying)
        assertTrue(viewModel.recordingProgress.value.amplitudes.isNotEmpty())

        viewModel.stopRecording()
        assertFalse(viewModel.uiState.value.isRecording)
        assertTrue(viewModel.recordingProgress.value.amplitudes.isEmpty())
    }

    @Test
    fun togglePlayback_extractsWaveformOnceAndCachesLocally() = runTest {
        val rec1 = VoiceRecording("r1.m4a", "/tmp/r1.m4a", "REC 1", 1000L, 5000L)
        store.recordings.add(rec1)

        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.togglePlayback(rec1)
        assertEquals(waveformExtractor.sampleWaveform, viewModel.uiState.value.waveformsByPath[rec1.filePath])
        assertEquals(1, waveformExtractor.extractCallCount)
        assertEquals(waveformExtractor.sampleWaveform, store.waveforms[rec1.filePath])

        // Replaying or opening a fresh ViewModel should read from cache without re-extracting.
        val secondViewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { secondViewModel.uiState.collect() }
        secondViewModel.togglePlayback(rec1)
        assertEquals(1, waveformExtractor.extractCallCount)
        assertEquals(waveformExtractor.sampleWaveform, secondViewModel.uiState.value.waveformsByPath[rec1.filePath])
    }

    @Test
    fun togglePlayback_switchesFromOldRecordingToNewRecording() = runTest {
        val rec1 = VoiceRecording("r1.m4a", "/tmp/r1.m4a", "REC 1", 1000L, 5000L)
        val rec2 = VoiceRecording("r2.m4a", "/tmp/r2.m4a", "REC 2", 2000L, 8000L)
        store.recordings.addAll(listOf(rec2, rec1))

        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.togglePlayback(rec1)
        assertEquals(rec1.filePath, viewModel.uiState.value.playback.playingFilePath)
        assertTrue(viewModel.uiState.value.playback.isPlaying)

        viewModel.togglePlayback(rec2)
        assertEquals(rec2.filePath, viewModel.uiState.value.playback.playingFilePath)
        assertTrue(viewModel.uiState.value.playback.isPlaying)

        viewModel.togglePlayback(rec2)
        assertEquals(rec2.filePath, viewModel.uiState.value.playback.playingFilePath)
        assertFalse(viewModel.uiState.value.playback.isPlaying)
    }

    @Test
    fun startRecording_whenRecorderFails_setsLocalizedResourceError() = runTest {
        recorder.startError = IllegalStateException("/data/internal/secret.m4a: open failed")
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.startRecording()

        assertFalse(viewModel.uiState.value.isRecording)
        assertEquals(
            UiText.Resource(R.string.voice_recorder_error_start),
            viewModel.uiState.value.errorMessage,
        )
    }

    @Test
    fun cancelRecording_cancelsRecorderAndResetsProgress() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        recorder.nextAmplitude = 0.6f
        viewModel.startRecording()
        advanceTimeBy(250L)
        assertTrue(viewModel.uiState.value.isRecording)
        assertTrue(viewModel.recordingProgress.value.amplitudes.isNotEmpty())

        viewModel.cancelRecording()

        assertTrue(recorder.wasCancelled)
        assertFalse(viewModel.uiState.value.isRecording)
        assertTrue(viewModel.recordingProgress.value.amplitudes.isEmpty())
    }

    @Test
    fun deleteRecording_stopsPlaybackAndClearsCachedWaveform() = runTest {
        val rec1 = VoiceRecording("r1.m4a", "/tmp/r1.m4a", "REC 1", 1000L, 5000L)
        store.recordings.add(rec1)

        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.togglePlayback(rec1)
        assertTrue(viewModel.uiState.value.playback.isPlaying)

        viewModel.deleteRecording(rec1)
        assertNull(viewModel.uiState.value.playback.playingFilePath)
        assertNull(viewModel.uiState.value.waveformsByPath[rec1.filePath])
        assertTrue(viewModel.uiState.value.recordings.isEmpty())
    }

    private class FakeAudioRecorder : AudioRecorder {
        var nextAmplitude: Float = 0f
        var isStarted: Boolean = false
        var wasCancelled: Boolean = false
        var startError: Throwable? = null

        override fun start(outputFile: File) {
            startError?.let { throw it }
            isStarted = true
        }

        override fun stop() {
            isStarted = false
        }

        override fun cancel() {
            isStarted = false
            wasCancelled = true
        }

        override fun normalizedAmplitude(): Float = nextAmplitude

        override fun release() {
            isStarted = false
        }
    }

    private class FakeAudioPlayer : AudioPlayer {
        override val player: Player? = null
        private val _state = MutableStateFlow(PlaybackState())
        override val state: StateFlow<PlaybackState> = _state.asStateFlow()

        override fun togglePlay(filePath: String) {
            val current = _state.value
            _state.value = if (current.playingFilePath == filePath) {
                current.copy(isPlaying = !current.isPlaying)
            } else {
                PlaybackState(
                    playingFilePath = filePath,
                    isPlaying = true,
                )
            }
        }

        override fun pause() {
            _state.value = _state.value.copy(isPlaying = false)
        }

        override fun stop() {
            _state.value = PlaybackState()
        }

        override fun release() {
            _state.value = PlaybackState()
        }
    }

    private class FakeAudioWaveformExtractor : AudioWaveformExtractor {
        val sampleWaveform = listOf(0.2f, 0.6f, 1f, 0.4f)
        var extractCallCount: Int = 0

        override suspend fun extract(filePath: String, sampleCount: Int): List<Float> {
            extractCallCount++
            return sampleWaveform
        }
    }

    private class FakeVoiceRecordingStore : VoiceRecordingStore {
        val recordings = mutableListOf<VoiceRecording>()
        val waveforms = mutableMapOf<String, List<Float>>()
        private var counter = 0

        override fun listRecordings(): List<VoiceRecording> = recordings.toList()

        override fun createOutputFile(): File {
            counter++
            val file = File("/tmp/rec_$counter.m4a")
            recordings.add(
                0,
                VoiceRecording(
                    id = file.name,
                    filePath = file.absolutePath,
                    displayName = "REC $counter",
                    createdAtMillis = counter.toLong(),
                    durationMillis = 1_000L,
                ),
            )
            return file
        }

        override fun deleteRecording(filePath: String): Boolean {
            waveforms.remove(filePath)
            return recordings.removeAll { it.filePath == filePath }
        }

        override fun readWaveform(filePath: String): List<Float>? = waveforms[filePath]

        override fun saveWaveform(filePath: String, samples: List<Float>) {
            waveforms[filePath] = samples
        }
    }
}
