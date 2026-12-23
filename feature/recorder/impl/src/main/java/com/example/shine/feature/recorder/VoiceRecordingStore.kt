package com.example.shine.feature.recorder

import android.content.Context
import android.media.MediaMetadataRetriever
import com.example.shine.core.common.util.TimeFormatter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

interface VoiceRecordingStore {
    fun listRecordings(): List<VoiceRecording>
    fun createOutputFile(): File
    fun deleteRecording(filePath: String): Boolean
    fun readWaveform(filePath: String): List<Float>?
    fun saveWaveform(filePath: String, samples: List<Float>)
}

class LocalVoiceRecordingStore @Inject constructor(
    @ApplicationContext private val context: Context,
) : VoiceRecordingStore {

    // Cache duration by file path + lastModified to avoid re-running MediaMetadataRetriever on every reload.
    private val durationCache = ConcurrentHashMap<String, Pair<Long, Long>>()

    private val recordingsDir: File
        get() = File(context.filesDir, VoiceRecorderConstants.RECORDINGS_DIR_NAME).apply { mkdirs() }

    override fun listRecordings(): List<VoiceRecording> {
        val files = recordingsDir.listFiles { file ->
            file.isFile && file.extension.equals(VoiceRecorderConstants.FILE_EXTENSION, ignoreCase = true)
        } ?: return emptyList()

        return files
            .map { file -> file to file.lastModified() }
            .sortedByDescending { (_, lastModified) -> lastModified }
            .map { (file, lastModified) ->
                VoiceRecording(
                    id = file.name,
                    filePath = file.absolutePath,
                    displayName = "${VoiceRecorderConstants.RECORDING_DISPLAY_PREFIX} ${TimeFormatter.formatShortDateTime(lastModified)}",
                    createdAtMillis = lastModified,
                    durationMillis = cachedDurationMillis(file, lastModified),
                )
            }
    }

    override fun createOutputFile(): File {
        val timestamp = TimeFormatter.formatFileTimestamp()
        return File(
            recordingsDir,
            "${VoiceRecorderConstants.RECORDING_FILE_PREFIX}$timestamp.${VoiceRecorderConstants.FILE_EXTENSION}",
        )
    }

    override fun deleteRecording(filePath: String): Boolean {
        durationCache.remove(filePath)
        waveformFileFor(filePath).delete()
        return File(filePath).delete()
    }

    override fun readWaveform(filePath: String): List<Float>? {
        val file = waveformFileFor(filePath)
        if (!file.isFile) return null
        return runCatching {
            file.readText()
                .split(',')
                .mapNotNull(String::toFloatOrNull)
                .takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    override fun saveWaveform(filePath: String, samples: List<Float>) {
        if (samples.isEmpty()) return
        runCatching {
            waveformFileFor(filePath).writeText(samples.joinToString(","))
        }
    }

    private fun waveformFileFor(audioFilePath: String): File =
        File("$audioFilePath.${VoiceRecorderConstants.WAVEFORM_FILE_EXTENSION}")

    private fun cachedDurationMillis(file: File, lastModified: Long): Long {
        val path = file.absolutePath
        val cached = durationCache[path]
        if (cached != null && cached.first == lastModified) return cached.second
        val duration = readDurationMillis(file)
        durationCache[path] = lastModified to duration
        return duration
    }

    private fun readDurationMillis(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }
}
