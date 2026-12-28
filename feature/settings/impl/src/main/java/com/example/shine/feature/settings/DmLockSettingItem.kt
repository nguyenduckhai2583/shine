package com.example.shine.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationRequest.Companion.biometricRequest
import androidx.biometric.AuthenticationResult
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.biometric.compose.rememberAuthenticationLauncher
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.model.BiometricAvailability

@Composable
internal fun DmLockSettingItem(
    availability: BiometricAvailability,
    isEnabled: Boolean,
    onDmLockChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val enableTitle = stringResource(R.string.settings_dm_lock_prompt_enable_title)
    val disableTitle = stringResource(R.string.settings_dm_lock_prompt_disable_title)
    val promptSubtitle = stringResource(R.string.settings_dm_lock_prompt_subtitle)
    var pendingTargetEnabled by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var errorMessage by remember { mutableStateOf<UiText?>(null) }

    val authLauncher = rememberAuthenticationLauncher { result ->
        val target = pendingTargetEnabled
        pendingTargetEnabled = null
        when (result) {
            is AuthenticationResult.Success -> target?.let(onDmLockChange)

            is AuthenticationResult.CustomFallbackSelected -> Unit

            is AuthenticationResult.Error -> {
                errorMessage = resolveDmLockErrorMessage(result.errorCode)
            }
        }
    }

    if (availability == BiometricAvailability.AVAILABLE) {
        SettingsSwitchItem(
            icon = Icons.Filled.Lock,
            title = stringResource(R.string.settings_dm_lock_title),
            subtitle = stringResource(
                if (isEnabled) R.string.settings_dm_lock_enabled else R.string.settings_dm_lock_disabled,
            ),
            checked = isEnabled,
        ) { targetEnabled ->
            if (pendingTargetEnabled == null) {
                pendingTargetEnabled = targetEnabled
                val request = biometricRequest(
                    title = if (targetEnabled) enableTitle else disableTitle,
                    AuthenticationRequest.Biometric.Fallback.DeviceCredential,
                ) {
                    setSubtitle(promptSubtitle)
                    setMinStrength(AuthenticationRequest.Biometric.Strength.Class2)
                }
                authLauncher.launch(request)
            }
        }
    } else {
        SettingsNavigationItem(
            icon = Icons.Filled.Lock,
            title = stringResource(R.string.settings_dm_lock_title),
            subtitle = stringResource(R.string.settings_dm_lock_not_enrolled),
        ) {
            context.openBiometricEnrollSettings()
        }
    }

    errorMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { errorMessage = null },
            title = { Text(stringResource(R.string.settings_dm_lock_title)) },
            text = { Text(message.asString()) },
            confirmButton = {
                TextButton(onClick = { errorMessage = null }) {
                    Text(stringResource(R.string.settings_dm_lock_dialog_ok))
                }
            },
        )
    }
}

internal fun resolveDmLockErrorMessage(errorCode: Int): UiText? = when (errorCode) {
    BiometricPrompt.ERROR_USER_CANCELED,
    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
    BiometricPrompt.ERROR_CANCELED,
    -> null

    BiometricPrompt.ERROR_LOCKOUT -> UiText.Resource(R.string.settings_dm_lock_error_lockout)

    BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> UiText.Resource(R.string.settings_dm_lock_error_lockout_permanent)

    else -> UiText.Resource(R.string.settings_dm_lock_error_generic)
}

private fun Context.openBiometricEnrollSettings() {
    val enrollIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
            putExtra(
                Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            )
        }
    } else {
        Intent(Settings.ACTION_SECURITY_SETTINGS)
    }
    try {
        startActivity(enrollIntent)
    } catch (_: ActivityNotFoundException) {
        runCatching { startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
    }
}
