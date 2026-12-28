package com.example.shine.feature.dm.lock

import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationRequest.Companion.biometricRequest
import androidx.biometric.AuthenticationResult
import androidx.biometric.compose.rememberAuthenticationLauncher
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.designsystem.component.ShineTopAppBar
import com.example.shine.core.model.DmLockState
import com.example.shine.feature.dm.R

@Composable
fun DmLockGate(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    viewModel: DmLockViewModel = hiltViewModel(),
    content: @Composable () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (uiState.lockState) {
        DmLockState.LOADING -> Scaffold(modifier = modifier) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }

        DmLockState.LOCKED -> LockedDmPromptGate(
            errorMessage = uiState.errorMessage,
            onBack = onBack,
            onUnlockSuccess = viewModel::onUnlockSucceeded,
            onClearError = viewModel::onClearError,
            onUnlockError = viewModel::onUnlockError,
            modifier = modifier,
        )

        DmLockState.UNLOCKED -> content()
    }
}

@Composable
private fun LockedDmPromptGate(
    errorMessage: UiText?,
    onBack: (() -> Unit)?,
    onUnlockSuccess: () -> Unit,
    onClearError: () -> Unit,
    onUnlockError: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val promptTitle = stringResource(R.string.dm_lock_prompt_title)
    val promptSubtitle = stringResource(R.string.dm_lock_prompt_subtitle)
    var hasAutoPrompted by rememberSaveable { mutableStateOf(value = false) }

    val authLauncher = rememberAuthenticationLauncher { result ->
        when (result) {
            is AuthenticationResult.Success -> onUnlockSuccess()
            is AuthenticationResult.CustomFallbackSelected -> onClearError()
            is AuthenticationResult.Error -> onUnlockError(result.errorCode)
        }
    }

    val launchPrompt: () -> Unit = {
        val request = biometricRequest(
            title = promptTitle,
            AuthenticationRequest.Biometric.Fallback.DeviceCredential,
        ) {
            setSubtitle(promptSubtitle)
            setMinStrength(AuthenticationRequest.Biometric.Strength.Class2)
            setIsConfirmationRequired(isConfirmationRequired = false)
        }
        authLauncher.launch(request)
    }

    LaunchedEffect(Unit) {
        if (!hasAutoPrompted) {
            hasAutoPrompted = true
            launchPrompt()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            ShineTopAppBar(
                title = stringResource(R.string.dm_lock_topbar_title),
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .testTag("dm_detail_locked_content"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.dm_lock_title),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.dm_lock_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                errorMessage?.let { message ->
                    Text(
                        text = message.asString(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                }
                Button(
                    onClick = {
                        onClearError()
                        launchPrompt()
                    },
                    modifier = Modifier.testTag("dm_detail_unlock_button"),
                ) {
                    Text(stringResource(R.string.dm_lock_unlock_button))
                }
            }
        }
    }
}
