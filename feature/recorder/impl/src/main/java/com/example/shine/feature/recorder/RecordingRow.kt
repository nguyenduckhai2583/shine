package com.example.shine.feature.recorder

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.material3.indicator.ProgressSlider
import androidx.media3.ui.compose.state.rememberProgressStateWithTickCount
import androidx.media3.ui.compose.state.rememberProgressStateWithTickInterval
import com.example.shine.core.common.util.TimeFormatter

@Composable
internal fun RecordingRow(
    recording: VoiceRecording,
    isCurrent: Boolean,
    isPlaying: Boolean,
    player: Player?,
    waveform: List<Float>,
    enabled: Boolean,
    onTogglePlay: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
    ) {
        ListItem(
            leadingContent = {
                FilledTonalIconButton(
                    onClick = onTogglePlay,
                    enabled = enabled,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(
                            if (isPlaying) R.string.voice_recorder_cd_pause else R.string.voice_recorder_cd_play,
                        ),
                    )
                }
            },
            supportingContent = {
                if (isCurrent && player != null) {
                    ActivePlaybackTimer(
                        player = player,
                        fallbackDurationMillis = recording.durationMillis,
                    )
                } else {
                    Text(
                        text = TimeFormatter.formatDuration(recording.durationMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            trailingContent = {
                IconButton(
                    onClick = onDelete,
                    enabled = enabled,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = stringResource(R.string.voice_recorder_cd_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        ) {
            Text(
                text = recording.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
            )
        }

        AnimatedVisibility(
            visible = isCurrent && player != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            if (player != null) {
                ActivePlaybackControls(
                    player = player,
                    waveform = waveform,
                )
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun ActivePlaybackTimer(
    player: Player,
    fallbackDurationMillis: Long,
) {
    val progressState = rememberProgressStateWithTickInterval(
        player = player,
        tickIntervalMs = VoiceRecorderConstants.PLAYBACK_TIMER_TICK_MS,
    )
    val duration = progressState.durationMs.takeIf { it > 0L } ?: fallbackDurationMillis
    Text(
        text = "${TimeFormatter.formatDuration(progressState.currentPositionMs)} / ${
            TimeFormatter.formatDuration(
                duration,
            )
        }",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun ActivePlaybackControls(
    player: Player,
    waveform: List<Float>,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp),
    ) {
        if (waveform.isNotEmpty()) {
            val waveformProgress = rememberProgressStateWithTickCount(
                player = player,
                totalTickCount = waveform.size,
            )
            PlaybackWaveform(
                amplitudes = waveform,
                progress = { waveformProgress.currentPositionProgress },
                onSeek = { fraction ->
                    val duration = player.duration
                    if (duration > 0L) {
                        player.seekTo((fraction * duration).toLong())
                    }
                },
            )
            Spacer(Modifier.height(4.dp))
        }

        ProgressSlider(
            player = player,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
