package com.example.shine.feature.recorder

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
internal fun AudioWaveform(
    amplitudes: List<Float>,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
    barWidth: Dp = 3.dp,
    barGap: Dp = 3.dp,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        val barWidthPx = barWidth.toPx()
        val gapPx = barGap.toPx()
        val stepPx = barWidthPx + gapPx
        val maxVisibleBars = (size.width / stepPx).toInt().coerceAtLeast(1)
        val visible = amplitudes.takeLast(maxVisibleBars)
        val centerY = size.height / 2f
        val corner = CornerRadius(barWidthPx / 2f, barWidthPx / 2f)

        val startX = size.width - visible.size * stepPx + gapPx / 2f
        visible.forEachIndexed { index, amplitude ->
            val barHeight = (size.height * amplitude.coerceIn(VoiceRecorderConstants.MIN_BAR_AMPLITUDE, 1f))
                .coerceAtLeast(barWidthPx)
            val x = startX + index * stepPx
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x = x, y = centerY - barHeight / 2f),
                size = Size(width = barWidthPx, height = barHeight),
                cornerRadius = corner,
            )
        }
    }
}

@Composable
internal fun PlaybackWaveform(
    amplitudes: List<Float>,
    progress: () -> Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    playedColor: Color = MaterialTheme.colorScheme.primary,
    unplayedColor: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    val currentOnSeek by rememberUpdatedState(onSeek)
    var isDragging by remember { mutableStateOf(false) }
    var seekPosition by remember { mutableFloatStateOf(0f) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(amplitudes.size) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        currentOnSeek((offset.x / size.width).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(amplitudes.size) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        if (size.width > 0) {
                            isDragging = true
                            seekPosition = (offset.x / size.width).coerceIn(0f, 1f)
                        }
                    },
                    onDragEnd = {
                        currentOnSeek(seekPosition)
                        isDragging = false
                    },
                    onDragCancel = { isDragging = false },
                ) { change, _ ->
                    change.consume()
                    if (size.width > 0) {
                        seekPosition = (change.position.x / size.width).coerceIn(0f, 1f)
                    }
                }
            },
    ) {
        if (amplitudes.isEmpty()) return@Canvas
        val slotWidth = size.width / amplitudes.size
        val barWidthPx = (slotWidth * 0.6f).coerceIn(2.dp.toPx(), 4.dp.toPx())
        val centerY = size.height / 2f
        val corner = CornerRadius(barWidthPx / 2f, barWidthPx / 2f)
        val currentProgress = (if (isDragging) seekPosition else progress()).coerceIn(0f, 1f)

        amplitudes.forEachIndexed { index, amplitude ->
            val barFraction = (index + 0.5f) / amplitudes.size
            val barHeight = (size.height * amplitude.coerceIn(VoiceRecorderConstants.MIN_BAR_AMPLITUDE, 1f))
                .coerceAtLeast(barWidthPx)
            val x = index * slotWidth + (slotWidth - barWidthPx) / 2f
            drawRoundRect(
                color = if (barFraction <= currentProgress) playedColor else unplayedColor,
                topLeft = Offset(x = x, y = centerY - barHeight / 2f),
                size = Size(width = barWidthPx, height = barHeight),
                cornerRadius = corner,
            )
        }
    }
}
