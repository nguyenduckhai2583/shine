package com.example.shine.feature.recorder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import com.example.shine.core.audio.AudioPlayer
import com.example.shine.core.audio.AudioRecorder
import com.example.shine.core.audio.AudioWaveformExtractor
import com.example.shine.core.audio.PlaybackState
import com.example.shine.core.common.di.IoDispatcher
import com.example.shine.core.common.ui.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

data class VoiceRecorderUiState(
    val recordings: List<VoiceRecording> = emptyList(),
    val isRecording: Boolean = false,
    val playback: PlaybackState = PlaybackState(),
    val waveformsByPath: Map<String, List<Float>> = emptyMap(),
    val errorMessage: UiText? = null,
)

data class RecordingProgress(
    val elapsedMillis: Long = 0L,
    val amplitudes: List<Float> = emptyList(),
)

@HiltViewModel
class VoiceRecorderViewModel @Inject constructor(
    private val audioRecorder: AudioRecorder,
    private val audioPlayer: AudioPlayer,
    private val waveformExtractor: AudioWaveformExtractor,
    private val recordingStore: VoiceRecordingStore,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    private data class RecorderDraftState(
        val recordings: List<VoiceRecording> = emptyList(),
        val isRecording: Boolean = false,
        val waveformsByPath: Map<String, List<Float>> = emptyMap(),
        val errorMessage: UiText? = null,
    )

    private val draftState = MutableStateFlow(RecorderDraftState())
    private val _recordingProgress = MutableStateFlow(RecordingProgress())

    /** Hot state updated at ~12fps while recording; collect only in the waveform leaf composable. */
    val recordingProgress: StateFlow<RecordingProgress> = _recordingProgress.asStateFlow()

    /** Underlying Media3 Player for leaf composables using media3-ui-compose progress state. */
    val player: Player?
        get() = audioPlayer.player

    val uiState: StateFlow<VoiceRecorderUiState> = combine(
        draftState,
        audioPlayer.state,
    ) { draft, playback ->
        VoiceRecorderUiState(
            recordings = draft.recordings,
            isRecording = draft.isRecording,
            playback = playback,
            waveformsByPath = draft.waveformsByPath,
            errorMessage = draft.errorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VoiceRecorderUiState(),
    )

    private var recordingTickerJob: Job? = null
    private var isRecordingTransitioning: Boolean = false
    private val extractingPaths = mutableSetOf<String>()

    init {
        loadRecordings()
    }

    fun startRecording() {
        if (draftState.value.isRecording || isRecordingTransitioning) return
        isRecordingTransitioning = true
        audioPlayer.stop()

        viewModelScope.launch {
            val result = try {
                runCatching {
                    withContext(ioDispatcher) {
                        val outputFile = recordingStore.createOutputFile()
                        audioRecorder.start(outputFile)
                    }
                }
            } finally {
                isRecordingTransitioning = false
            }

            result.onSuccess {
                _recordingProgress.value = RecordingProgress()
                draftState.update { it.copy(isRecording = true, errorMessage = null) }
                startRecordingTicker()
            }.onFailure {
                draftState.update {
                    it.copy(errorMessage = UiText.Resource(R.string.voice_recorder_error_start))
                }
            }
        }
    }

    fun stopRecording() {
        if (!draftState.value.isRecording || isRecordingTransitioning) return
        isRecordingTransitioning = true
        resetRecordingState()

        viewModelScope.launch {
            try {
                val recordings = withContext(ioDispatcher) {
                    audioRecorder.stop()
                    recordingStore.listRecordings()
                }
                draftState.update { it.copy(recordings = recordings) }
            } finally {
                isRecordingTransitioning = false
            }
        }
    }

    fun cancelRecording() {
        if (!draftState.value.isRecording || isRecordingTransitioning) return
        isRecordingTransitioning = true
        resetRecordingState()

        viewModelScope.launch {
            try {
                withContext(ioDispatcher) {
                    audioRecorder.cancel()
                }
            } finally {
                isRecordingTransitioning = false
            }
        }
    }

    fun togglePlayback(recording: VoiceRecording) {
        if (draftState.value.isRecording) return
        audioPlayer.togglePlay(recording.filePath)
        ensureWaveformLoaded(recording.filePath)
    }

    fun pausePlayback() {
        audioPlayer.pause()
    }

    fun deleteRecording(recording: VoiceRecording) {
        if (audioPlayer.state.value.playingFilePath == recording.filePath) {
            audioPlayer.stop()
        }
        viewModelScope.launch {
            withContext(ioDispatcher) {
                recordingStore.deleteRecording(recording.filePath)
            }
            draftState.update { it.copy(waveformsByPath = it.waveformsByPath - recording.filePath) }
            loadRecordings()
        }
    }

    fun clearError() {
        draftState.update { it.copy(errorMessage = null) }
    }

    override fun onCleared() {
        recordingTickerJob?.cancel()
        if (draftState.value.isRecording) {
            audioRecorder.cancel()
        } else {
            audioRecorder.release()
        }
        audioPlayer.release()
    }

    private fun resetRecordingState() {
        recordingTickerJob?.cancel()
        recordingTickerJob = null
        _recordingProgress.value = RecordingProgress()
        draftState.update { it.copy(isRecording = false) }
    }

    private fun loadRecordings() {
        viewModelScope.launch {
            val recordings = withContext(ioDispatcher) {
                recordingStore.listRecordings()
            }
            draftState.update { it.copy(recordings = recordings) }
        }
    }

    private fun ensureWaveformLoaded(filePath: String) {
        if (filePath in draftState.value.waveformsByPath || !extractingPaths.add(filePath)) return
        viewModelScope.launch {
            try {
                val cached = withContext(ioDispatcher) { recordingStore.readWaveform(filePath) }
                val waveform = cached ?: waveformExtractor.extract(
                    filePath = filePath,
                    sampleCount = VoiceRecorderConstants.PLAYBACK_WAVEFORM_BARS,
                ).also { extracted ->
                    if (extracted.isNotEmpty()) {
                        withContext(ioDispatcher) {
                            recordingStore.saveWaveform(filePath, extracted)
                        }
                    }
                }
                if (waveform.isNotEmpty()) {
                    draftState.update { it.copy(waveformsByPath = it.waveformsByPath + (filePath to waveform)) }
                }
            } finally {
                extractingPaths.remove(filePath)
            }
        }
    }

    private fun startRecordingTicker() {
        recordingTickerJob?.cancel()
        val startedAtNanos = System.nanoTime()
        recordingTickerJob = viewModelScope.launch {
            while (true) {
                delay(VoiceRecorderConstants.WAVEFORM_SAMPLE_INTERVAL_MS.milliseconds)
                val elapsedMillis = (System.nanoTime() - startedAtNanos) / 1_000_000L
                val amplitude = withContext(ioDispatcher) { audioRecorder.normalizedAmplitude() }
                    .coerceIn(VoiceRecorderConstants.MIN_BAR_AMPLITUDE, 1f)
                _recordingProgress.update { current ->
                    current.copy(
                        elapsedMillis = elapsedMillis,
                        amplitudes = (current.amplitudes + amplitude)
                            .takeLast(VoiceRecorderConstants.MAX_WAVEFORM_BARS),
                    )
                }
            }
        }
    }
}
