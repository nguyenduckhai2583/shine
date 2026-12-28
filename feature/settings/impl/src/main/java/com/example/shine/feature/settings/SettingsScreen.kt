package com.example.shine.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shine.core.common.permission.AppPermission
import com.example.shine.core.common.permission.PermissionStatus
import com.example.shine.core.common.permission.isBubblesSupported
import com.example.shine.core.common.permission.rememberPermissionState
import com.example.shine.core.model.AppLanguage
import com.example.shine.core.model.AppTheme
import com.example.shine.core.model.BiometricAvailability

@Composable
fun SettingsRoute(
    onPlanixClick: () -> Unit,
    onProfileClick: () -> Unit,
    onAlarmClick: () -> Unit,
    onMapClick: () -> Unit,
    modifier: Modifier = Modifier,
    onVoiceRecorderClick: () -> Unit = {},
    onMeetingClick: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshBiometricAvailability()
    }

    SettingsContent(
        uiState = uiState,
        onPlanixClick = onPlanixClick,
        onSignOut = viewModel::signOut,
        modifier = modifier,
        onLanguageSelect = viewModel::setLanguage,
        onThemeSelect = viewModel::setTheme,
        onProfileClick = onProfileClick,
        onAlarmClick = onAlarmClick,
        onMapClick = onMapClick,
        onVoiceRecorderClick = onVoiceRecorderClick,
        onMeetingClick = onMeetingClick,
        onDmLockChange = viewModel::setDmLockEnabled,
    )
}

@Composable
fun SettingsContent(
    uiState: SettingsUiState,
    onPlanixClick: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    onLanguageSelect: (AppLanguage) -> Unit = {},
    onThemeSelect: (AppTheme) -> Unit = {},
    onProfileClick: () -> Unit = {},
    onAlarmClick: () -> Unit = {},
    onMapClick: () -> Unit = {},
    onVoiceRecorderClick: () -> Unit = {},
    onMeetingClick: () -> Unit = {},
    onDmLockChange: (Boolean) -> Unit = {},
) {
    var activeDialog by rememberSaveable { mutableStateOf<SettingsDialog?>(null) }
    val notificationPermissionState = rememberPermissionState(AppPermission.PostNotifications) { status ->
        if (status == PermissionStatus.PermanentDenied) {
            activeDialog = SettingsDialog.NotificationSettings
        }
    }
    val isNotificationsEnabled = notificationPermissionState.status == PermissionStatus.Granted

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        ProfileHeader(
            displayName = uiState.displayName,
            userEmail = uiState.userEmail,
            avatarUrl = uiState.avatarUrl,
            onClick = onProfileClick,
        )

        SettingsSectionHeader(title = stringResource(R.string.settings_section_integrations))

        SettingsNavigationItem(
            icon = Icons.AutoMirrored.Filled.Assignment,
            title = stringResource(R.string.settings_planix_title),
            subtitle = stringResource(R.string.settings_planix_subtitle),
            onClick = onPlanixClick,
        )
        SettingsNavigationItem(
            icon = Icons.Filled.Alarm,
            title = stringResource(R.string.settings_alarms_title),
            subtitle = stringResource(R.string.settings_alarms_subtitle),
            onClick = onAlarmClick,
        )
        if (uiState.isMapFeatureEnabled) {
            SettingsNavigationItem(
                icon = Icons.Filled.Map,
                title = stringResource(R.string.settings_map_title),
                subtitle = stringResource(R.string.settings_map_subtitle),
                onClick = onMapClick,
            )
        }
        SettingsNavigationItem(
            icon = Icons.Filled.Mic,
            title = stringResource(R.string.settings_voice_recorder_title),
            subtitle = stringResource(R.string.settings_voice_recorder_subtitle),
            onClick = onVoiceRecorderClick,
        )
        SettingsNavigationItem(
            icon = Icons.Filled.Videocam,
            title = stringResource(R.string.settings_meeting_title),
            subtitle = stringResource(R.string.settings_meeting_subtitle),
            onClick = onMeetingClick,
        )

        SettingsSectionHeader(title = stringResource(R.string.settings_section_account))

        SettingsSwitchItem(
            icon = Icons.Filled.Notifications,
            title = stringResource(R.string.settings_notifications_title),
            subtitle = stringResource(
                if (isNotificationsEnabled) {
                    R.string.settings_notifications_enabled
                } else {
                    R.string.settings_notifications_disabled
                },
            ),
            checked = isNotificationsEnabled,
        ) { enable ->
            if (enable) {
                notificationPermissionState.request()
            } else {
                notificationPermissionState.openSettings()
            }
        }
        if (isBubblesSupported()) {
            ChatBubblesSettingItem(isNotificationsEnabled = isNotificationsEnabled)
        }
        if (uiState.biometricAvailability != BiometricAvailability.UNAVAILABLE) {
            DmLockSettingItem(
                availability = uiState.biometricAvailability,
                isEnabled = uiState.isDmLockEnabled,
                onDmLockChange = onDmLockChange,
            )
        }
        SettingsNavigationItem(
            icon = Icons.Filled.Language,
            title = stringResource(R.string.settings_language_title),
            subtitle = languageDisplayName(uiState.currentLanguage),
        ) {
            activeDialog = SettingsDialog.Language
        }
        SettingsNavigationItem(
            icon = Icons.Filled.Palette,
            title = stringResource(R.string.settings_theme_title),
            subtitle = themeDisplayName(uiState.currentTheme),
        ) {
            activeDialog = SettingsDialog.Theme
        }
        SettingsNavigationItem(
            icon = Icons.Default.Person,
            title = stringResource(R.string.settings_profile_title),
            subtitle = stringResource(R.string.settings_profile_subtitle),
            onClick = onProfileClick,
        )
        ListItem(
            modifier = Modifier.clickable(onClick = onSignOut),
            leadingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
        ) {
            Text(
                text = stringResource(R.string.settings_sign_out),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    SettingsDialogs(
        activeDialog = activeDialog,
        currentLanguage = uiState.currentLanguage,
        currentTheme = uiState.currentTheme,
        onOpenNotificationSettings = notificationPermissionState::openSettings,
        onLanguageSelect = { language ->
            activeDialog = null
            if (language != uiState.currentLanguage) {
                onLanguageSelect(language)
            }
        },
        onThemeSelect = { theme ->
            activeDialog = null
            if (theme != uiState.currentTheme) {
                onThemeSelect(theme)
            }
        },
    ) {
        activeDialog = null
    }
}
