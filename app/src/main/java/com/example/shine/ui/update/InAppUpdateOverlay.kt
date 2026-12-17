package com.example.shine.ui.update

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shine.R
import com.example.shine.core.common.util.openPlayStore
import com.example.shine.update.InAppUpdateRequest

@Composable
fun InAppUpdateOverlay(
    modifier: Modifier = Modifier,
    viewModel: InAppUpdateViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    InAppUpdateOverlayContent(
        uiState = uiState,
        onAppResumed = viewModel::onAppResumed,
        onLaunchRequest = viewModel::launchUpdateRequest,
        onUpdateFlowResult = viewModel::onUpdateFlowResult,
        onRetryForceUpdate = viewModel::onRetryForceUpdate,
        onCompleteFlexibleUpdate = viewModel::onCompleteFlexibleUpdate,
        modifier = modifier,
    )
}

@Composable
private fun InAppUpdateOverlayContent(
    uiState: InAppUpdateUiState,
    onAppResumed: () -> Unit,
    onLaunchRequest: (InAppUpdateRequest, ActivityResultLauncher<IntentSenderRequest>) -> Unit,
    onUpdateFlowResult: (isSuccess: Boolean) -> Unit,
    onRetryForceUpdate: () -> Unit,
    onCompleteFlexibleUpdate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val updateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        onUpdateFlowResult(result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(uiState.pendingLaunchRequest) {
        val request = uiState.pendingLaunchRequest ?: return@LaunchedEffect
        onLaunchRequest(request, updateLauncher)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onAppResumed()
    }

    AnimatedVisibility(
        visible = uiState.isFlexibleUpdateDownloaded && !uiState.isForceUpdateRequired,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier
            .navigationBarsPadding()
            .padding(16.dp),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shape = MaterialTheme.shapes.medium,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.flexible_update_downloaded),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onCompleteFlexibleUpdate) {
                    Text(
                        text = stringResource(R.string.flexible_update_restart),
                        color = MaterialTheme.colorScheme.inversePrimary,
                    )
                }
            }
        }
    }

    if (uiState.showForceUpdateFallback) {
        AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
            ),
            title = { Text(text = stringResource(R.string.force_update_title)) },
            text = { Text(text = stringResource(R.string.force_update_message)) },
            confirmButton = {
                Button(onClick = { context.openPlayStore() }) {
                    Text(text = stringResource(R.string.force_update_action))
                }
            },
            dismissButton = {
                TextButton(onClick = onRetryForceUpdate) {
                    Text(text = stringResource(R.string.force_update_retry))
                }
            },
        )
    }
}
