package com.example.shine.feature.recorder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.example.shine.core.common.permission.AppPermission
import com.example.shine.core.common.permission.PermissionStatus
import com.example.shine.core.common.permission.rememberPermissionState
import com.example.shine.core.designsystem.component.PermissionSettingsDialog
import com.example.shine.core.designsystem.component.ShineTopAppBar
import kotlinx.coroutines.flow.StateFlow

@Composable
fun VoiceRecorderRoute(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    viewModel: VoiceRecorderViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showPermissionDialog by rememberSaveable { mutableStateOf(false) }

    val micPermission = rememberPermissionState(AppPermission.RecordAudio) { status ->
        when (status) {
            PermissionStatus.Granted -> viewModel.startRecording()
            PermissionStatus.PermanentDenied -> showPermissionDialog = true
            else -> Unit
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.pausePlayback()
        viewModel.stopRecording()
    }

    uiState.errorMessage?.let { error ->
        LaunchedEffect(error) {
            snackbarHostState.showSnackbar(error.asString(context))
            viewModel.clearError()
        }
    }

    VoiceRecorderScreen(
        uiState = uiState,
        recordingProgressFlow = viewModel.recordingProgress,
        player = viewModel.player,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onStartRecording = {
            when (micPermission.status) {
                PermissionStatus.Granted -> viewModel.startRecording()

                PermissionStatus.PermanentDenied -> showPermissionDialog = true

                PermissionStatus.Idle,
                PermissionStatus.Denied,
                -> micPermission.request()
            }
        },
        onStopRecording = viewModel::stopRecording,
        onCancelRecording = viewModel::cancelRecording,
        onTogglePlayback = viewModel::togglePlayback,
        onDeleteRecording = viewModel::deleteRecording,
        modifier = modifier,
    )

    if (showPermissionDialog) {
        PermissionSettingsDialog(
            title = stringResource(R.string.voice_recorder_permission_title),
            message = stringResource(R.string.voice_recorder_permission_message),
            onOpenSettings = micPermission::openSettings,
            onDismiss = { showPermissionDialog = false },
        )
    }
}

@Composable
internal fun VoiceRecorderScreen(
    uiState: VoiceRecorderUiState,
    recordingProgressFlow: StateFlow<RecordingProgress>,
    player: Player?,
    snackbarHostState: SnackbarHostState,
    onBack: (() -> Unit)?,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onTogglePlayback: (VoiceRecording) -> Unit,
    onDeleteRecording: (VoiceRecording) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            ShineTopAppBar(
                title = stringResource(R.string.voice_recorder_title),
                onBack = onBack,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            RecorderControlBar(
                isRecording = uiState.isRecording,
                recordingProgressFlow = recordingProgressFlow,
                onStart = onStartRecording,
                onStop = onStopRecording,
                onCancel = onCancelRecording,
            )
        },
    ) { innerPadding ->
        if (uiState.recordings.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.voice_recorder_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(R.string.voice_recorder_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                items(
                    items = uiState.recordings,
                    key = { it.id },
                    contentType = { "recording" },
                ) { recording ->
                    val isCurrent = uiState.playback.playingFilePath == recording.filePath
                    RecordingRow(
                        recording = recording,
                        isCurrent = isCurrent,
                        isPlaying = isCurrent && uiState.playback.isPlaying,
                        player = if (isCurrent) player else null,
                        waveform = uiState.waveformsByPath[recording.filePath].orEmpty(),
                        enabled = !uiState.isRecording,
                        onTogglePlay = { onTogglePlayback(recording) },
                        onDelete = { onDeleteRecording(recording) },
                        modifier = Modifier.animateItem(),
                    )
                    HorizontalDivider(modifier = Modifier.animateItem())
                }
            }
        }
    }
}
