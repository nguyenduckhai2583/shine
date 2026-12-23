package com.example.shine.core.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlin.math.sqrt

interface AudioRecorder {
    fun start(outputFile: File)
    fun stop()
    fun cancel()
    /** Returns the current microphone input level normalized to [0f, 1f]. */
    fun normalizedAmplitude(): Float
    fun release()
}

class AndroidAudioRecorder @Inject constructor(
    @ApplicationContext private val context: Context,
) : AudioRecorder {

    private var recorder: MediaRecorder? = null
    private var activeFile: File? = null

    override fun start(outputFile: File) {
        release()
        outputFile.parentFile?.mkdirs()

        val mediaRecorder = createMediaRecorder()
        try {
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44_100)
                setAudioEncodingBitRate(128_000)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            activeFile = outputFile
        } catch (t: Throwable) {
            runCatching { mediaRecorder.release() }
            outputFile.delete()
            throw t
        }
    }

    override fun stop() {
        val current = recorder ?: return
        val file = activeFile
        recorder = null
        activeFile = null
        val stopResult = runCatching { current.stop() }
        current.release()
        if (stopResult.isFailure) {
            // MediaRecorder.stop() throws when no valid audio was captured (e.g. instant stop).
            file?.delete()
        }
    }

    override fun cancel() {
        val fileToDelete = activeFile
        stop()
        fileToDelete?.delete()
    }

    override fun normalizedAmplitude(): Float {
        val raw = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
        val effective = (raw.coerceIn(0, MAX_MEDIA_RECORDER_AMPLITUDE) - NOISE_FLOOR_AMPLITUDE)
            .coerceAtLeast(0)
        val ratio = effective.toFloat() / (MAX_MEDIA_RECORDER_AMPLITUDE - NOISE_FLOOR_AMPLITUDE)
        return sqrt(ratio).coerceIn(0f, 1f)
    }

    override fun release() {
        val current = recorder ?: return
        recorder = null
        activeFile = null
        runCatching { current.stop() }
        current.release()
    }

    @Suppress("DEPRECATION")
    private fun createMediaRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }

    private companion object {
        const val MAX_MEDIA_RECORDER_AMPLITUDE = 32_767
        const val NOISE_FLOOR_AMPLITUDE = 500
    }
}
