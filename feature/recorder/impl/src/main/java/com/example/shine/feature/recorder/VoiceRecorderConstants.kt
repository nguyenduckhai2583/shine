package com.example.shine.feature.recorder

internal object VoiceRecorderConstants {
    const val RECORDINGS_DIR_NAME = "voice_recordings"
    const val RECORDING_FILE_PREFIX = "rec_"
    const val RECORDING_DISPLAY_PREFIX = "REC"
    const val FILE_EXTENSION = "m4a"
    const val WAVEFORM_FILE_EXTENSION = "wave"
    const val MIN_BAR_AMPLITUDE = 0.08f
    const val MAX_WAVEFORM_BARS = 60
    const val PLAYBACK_WAVEFORM_BARS = 50
    const val WAVEFORM_SAMPLE_INTERVAL_MS = 80L
    const val PLAYBACK_TIMER_TICK_MS = 1_000L
}
