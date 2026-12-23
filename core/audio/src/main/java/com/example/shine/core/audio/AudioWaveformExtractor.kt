package com.example.shine.core.audio

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import com.example.shine.core.common.di.DefaultDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.sqrt

interface AudioWaveformExtractor {
    suspend fun extract(filePath: String, sampleCount: Int = DEFAULT_SAMPLE_COUNT): List<Float>

    companion object {
        const val DEFAULT_SAMPLE_COUNT = 50
    }
}

/**
 * Decodes local audio files (.m4a, .mp3, .aac, etc.) to 16-bit PCM using Android's
 * MediaExtractor + MediaCodec and downsamples peak amplitudes into normalized [0f, 1f] bars.
 */
class MediaCodecWaveformExtractor @Inject constructor(
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : AudioWaveformExtractor {

    override suspend fun extract(filePath: String, sampleCount: Int): List<Float> =
        withContext(defaultDispatcher) {
            if (sampleCount <= 0) return@withContext emptyList()
            try {
                downsampleWaveform(decodePeaks(filePath), sampleCount)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                emptyList()
            }
        }

    private suspend fun decodePeaks(filePath: String): List<Int> {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        val peaks = mutableListOf<Int>()

        try {
            extractor.setDataSource(filePath)
            val audioTrackIndex = findAudioTrackIndex(extractor)
            if (audioTrackIndex < 0) return emptyList()

            extractor.selectTrack(audioTrackIndex)
            val format = extractor.getTrackFormat(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return emptyList()

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var eosPollRetries = 0

            while (!outputDone) {
                currentCoroutineContext().ensureActive()

                if (!inputDone) {
                    val inputIndex = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inputIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inputIndex)
                        val sampleSize = if (inputBuffer != null) {
                            extractor.readSampleData(inputBuffer, 0)
                        } else {
                            -1
                        }
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(
                                inputIndex,
                                0,
                                0,
                                0L,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                            )
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(
                                inputIndex,
                                0,
                                sampleSize,
                                extractor.sampleTime,
                                0,
                            )
                            extractor.advance()
                        }
                    }
                }

                val outputIndex = codec.dequeueOutputBuffer(bufferInfo, CODEC_TIMEOUT_US)
                if (outputIndex >= 0) {
                    eosPollRetries = 0
                    val outputBuffer = codec.getOutputBuffer(outputIndex)
                    if (outputBuffer != null && bufferInfo.size > 0) {
                        outputBuffer.position(bufferInfo.offset)
                        outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                        val shortBuffer = outputBuffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        var framePeak = 0
                        while (shortBuffer.hasRemaining()) {
                            val sample = abs(shortBuffer.get().toInt())
                            if (sample > framePeak) framePeak = sample
                        }
                        peaks.add(framePeak)
                    }
                    codec.releaseOutputBuffer(outputIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                } else if (inputDone && outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (++eosPollRetries >= MAX_EOS_POLL_RETRIES) {
                        outputDone = true
                    }
                }
            }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }

        return peaks
    }

    private fun findAudioTrackIndex(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)
            if (mime?.startsWith("audio/") == true) return i
        }
        return -1
    }

    private companion object {
        const val CODEC_TIMEOUT_US = 10_000L
        const val MAX_EOS_POLL_RETRIES = 50
    }
}

internal const val DEFAULT_WAVEFORM_NOISE_FLOOR = 500
internal const val DEFAULT_WAVEFORM_MIN_REFERENCE_PEAK = 6_000

internal fun downsampleWaveform(
    peaks: List<Int>,
    targetCount: Int,
    minAmplitude: Float = 0.08f,
    noiseFloor: Int = DEFAULT_WAVEFORM_NOISE_FLOOR,
    minReferencePeak: Int = DEFAULT_WAVEFORM_MIN_REFERENCE_PEAK,
): List<Float> {
    if (peaks.isEmpty() || targetCount <= 0) return emptyList()

    // Floor the reference ceiling so silent/near-silent recordings don't get auto-amplified to 100%.
    val referencePeak = (peaks.maxOrNull() ?: 0).coerceAtLeast(minReferencePeak)
    val effectiveRange = (referencePeak - noiseFloor).coerceAtLeast(1)
    return List(targetCount) { bucket ->
        val start = (bucket.toLong() * peaks.size / targetCount).toInt()
        val end = (((bucket + 1).toLong() * peaks.size) / targetCount)
            .toInt()
            .coerceIn(start + 1, peaks.size)

        var bucketPeak = 0
        for (i in start until end) {
            if (peaks[i] > bucketPeak) bucketPeak = peaks[i]
        }
        val effectivePeak = (bucketPeak - noiseFloor).coerceAtLeast(0)
        val ratio = effectivePeak.toFloat() / effectiveRange.toFloat()
        sqrt(ratio).coerceIn(minAmplitude, 1f)
    }
}
