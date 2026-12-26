package com.example.shine.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.shine.core.common.permission.AppPermission
import com.example.shine.core.common.permission.PermissionStatus
import com.example.shine.core.common.permission.isBubblesSupported
import com.example.shine.core.common.permission.isNotificationBubblesEnabled
import com.example.shine.core.common.permission.openNotificationBubbleSettings
import com.example.shine.core.common.permission.rememberPermissionState
import com.example.shine.core.designsystem.component.PermissionSettingsDialog
import com.example.shine.core.model.AppLanguage
import com.example.shine.core.model.AppTheme
import com.example.shine.core.navigation.sharedElement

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

    SettingsContent(
        uiState = uiState,
        onPlanixClick = onPlanixClick,
        onSignOut = viewModel::signOut,
        onLanguageSelect = viewModel::setLanguage,
        onThemeSelect = viewModel::setTheme,
        modifier = modifier,
        onProfileClick = onProfileClick,
        onAlarmClick = onAlarmClick,
        onMapClick = onMapClick,
        onVoiceRecorderClick = onVoiceRecorderClick,
        onMeetingClick = onMeetingClick,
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
) {
    var showNotificationSettingsDialog by rememberSaveable { mutableStateOf(value = false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(value = false) }
    var showThemeDialog by rememberSaveable { mutableStateOf(value = false) }
    val notificationPermissionState = rememberPermissionState(AppPermission.PostNotifications) { status ->
        if (status == PermissionStatus.PermanentDenied) {
            showNotificationSettingsDialog = true
        }
    }
    val isNotificationsEnabled = notificationPermissionState.status == PermissionStatus.Granted
    val onToggleNotifications: (Boolean) -> Unit = { enable ->
        if (enable) {
            notificationPermissionState.request()
        } else {
            notificationPermissionState.openSettings()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onProfileClick)
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .sharedElement(key = "user_avatar")
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                if (!uiState.avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = uiState.avatarUrl,
                        contentDescription = stringResource(R.string.settings_cd_user_avatar),
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Text(
                        text = uiState.displayName.take(1).uppercase().ifEmpty { "U" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Spacer(Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = uiState.displayName.ifEmpty { stringResource(R.string.settings_default_user) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (uiState.userEmail.isNotEmpty()) {
                    Text(
                        text = uiState.userEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = stringResource(R.string.settings_cd_view_profile),
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        HorizontalDivider()

        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.settings_section_integrations),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )

        ListItem(
            modifier = Modifier.clickable(onClick = onPlanixClick),
            leadingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Assignment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            supportingContent = { Text(stringResource(R.string.settings_planix_subtitle)) },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        ) {
            Text(stringResource(R.string.settings_planix_title))
        }

        ListItem(
            modifier = Modifier.clickable(onClick = onAlarmClick),
            leadingContent = {
                Icon(
                    imageVector = Icons.Filled.Alarm,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            supportingContent = { Text(stringResource(R.string.settings_alarms_subtitle)) },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        ) {
            Text(stringResource(R.string.settings_alarms_title))
        }

        if (uiState.isMapFeatureEnabled) {
            ListItem(
                modifier = Modifier.clickable(onClick = onMapClick),
                leadingContent = {
                    Icon(
                        imageVector = Icons.Filled.Map,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                supportingContent = { Text(stringResource(R.string.settings_map_subtitle)) },
                trailingContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            ) {
                Text(stringResource(R.string.settings_map_title))
            }
        }

        ListItem(
            modifier = Modifier.clickable(onClick = onVoiceRecorderClick),
            leadingContent = {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            supportingContent = { Text(stringResource(R.string.settings_voice_recorder_subtitle)) },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        ) {
            Text(stringResource(R.string.settings_voice_recorder_title))
        }

        ListItem(
            modifier = Modifier.clickable(onClick = onMeetingClick),
            leadingContent = {
                Icon(
                    imageVector = Icons.Filled.Videocam,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            supportingContent = { Text(stringResource(R.string.settings_meeting_subtitle)) },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        ) {
            Text(stringResource(R.string.settings_meeting_title))
        }

        HorizontalDivider()

        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.settings_section_account),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )

        ListItem(
            modifier = Modifier.clickable { onToggleNotifications(!isNotificationsEnabled) },
            leadingContent = {
                Icon(
                    imageVector = Icons.Filled.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            supportingContent = {
                Text(
                    stringResource(
                        if (isNotificationsEnabled) {
                            R.string.settings_notifications_enabled
                        } else {
                            R.string.settings_notifications_disabled
                        },
                    ),
                )
            },
            trailingContent = {
                Switch(
                    checked = isNotificationsEnabled,
                    onCheckedChange = onToggleNotifications,
                )
            },
        ) {
            Text(stringResource(R.string.settings_notifications_title))
        }

        if (isBubblesSupported()) {
            ChatBubblesSettingItem(isNotificationsEnabled = isNotificationsEnabled)
        }

        ListItem(
            modifier = Modifier.clickable { showLanguageDialog = true },
            leadingContent = {
                Icon(
                    imageVector = Icons.Filled.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            supportingContent = { Text(languageDisplayName(uiState.currentLanguage)) },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        ) {
            Text(stringResource(R.string.settings_language_title))
        }

        ListItem(
            modifier = Modifier.clickable { showThemeDialog = true },
            leadingContent = {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            supportingContent = { Text(themeDisplayName(uiState.currentTheme)) },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        ) {
            Text(stringResource(R.string.settings_theme_title))
        }

        ListItem(
            modifier = Modifier.clickable(onClick = onProfileClick),
            leadingContent = {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            supportingContent = { Text(stringResource(R.string.settings_profile_subtitle)) },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        ) {
            Text(stringResource(R.string.settings_profile_title))
        }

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

    if (showNotificationSettingsDialog) {
        PermissionSettingsDialog(
            title = stringResource(R.string.settings_notifications_dialog_title),
            message = stringResource(R.string.settings_notifications_dialog_message),
            onOpenSettings = notificationPermissionState::openSettings,
            onDismiss = { showNotificationSettingsDialog = false },
        )
    }

    if (showLanguageDialog) {
        OptionSelectionDialog(
            title = stringResource(R.string.settings_language_dialog_title),
            options = AppLanguage.entries,
            selectedOption = uiState.currentLanguage,
            optionLabel = { languageDisplayName(it) },
            onSelectOption = { language ->
                showLanguageDialog = false
                if (language != uiState.currentLanguage) {
                    onLanguageSelect(language)
                }
            },
            onDismiss = { showLanguageDialog = false },
        )
    }

    if (showThemeDialog) {
        OptionSelectionDialog(
            title = stringResource(R.string.settings_theme_dialog_title),
            options = AppTheme.entries,
            selectedOption = uiState.currentTheme,
            optionLabel = { themeDisplayName(it) },
            onSelectOption = { theme ->
                showThemeDialog = false
                if (theme != uiState.currentTheme) {
                    onThemeSelect(theme)
                }
            },
            onDismiss = { showThemeDialog = false },
        )
    }
}

@Composable
private fun <T> OptionSelectionDialog(
    title: String,
    options: List<T>,
    selectedOption: T,
    optionLabel: @Composable (T) -> String,
    onSelectOption: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                options.forEach { option ->
                    val selected = option == selectedOption
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected,
                                onClick = { onSelectOption(option) },
                                role = Role.RadioButton,
                            )
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = null,
                        )
                        Spacer(Modifier.size(12.dp))
                        Text(
                            text = optionLabel(option),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_language_cancel))
            }
        },
    )
}

@Composable
private fun ChatBubblesSettingItem(isNotificationsEnabled: Boolean) {
    val context = LocalContext.current
    var isBubblesEnabled by remember(context) { mutableStateOf(context.isNotificationBubblesEnabled()) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isBubblesEnabled = context.isNotificationBubblesEnabled()
    }

    val isEnabled = isNotificationsEnabled && isBubblesEnabled
    ListItem(
        modifier = Modifier.clickable { context.openNotificationBubbleSettings() },
        leadingContent = {
            Icon(
                imageVector = Icons.Filled.ChatBubble,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        supportingContent = {
            Text(
                stringResource(
                    if (isEnabled) {
                        R.string.settings_bubbles_enabled
                    } else {
                        R.string.settings_bubbles_disabled
                    },
                ),
            )
        },
        trailingContent = {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        Text(stringResource(R.string.settings_bubbles_title))
    }
}

@Composable
private fun languageDisplayName(language: AppLanguage): String = when (language) {
    AppLanguage.SYSTEM -> stringResource(R.string.settings_language_system)
    AppLanguage.ENGLISH -> stringResource(R.string.settings_language_english)
    AppLanguage.VIETNAMESE -> stringResource(R.string.settings_language_vietnamese)
}

@Composable
private fun themeDisplayName(theme: AppTheme): String = when (theme) {
    AppTheme.SYSTEM -> stringResource(R.string.settings_theme_system)
    AppTheme.LIGHT -> stringResource(R.string.settings_theme_light)
    AppTheme.DARK -> stringResource(R.string.settings_theme_dark)
    AppTheme.OCEAN -> stringResource(R.string.settings_theme_ocean)
}
