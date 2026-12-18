package com.example.shine.feature.alarm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shine.core.ads.ui.BannerAd
import com.example.shine.core.common.permission.AppPermission
import com.example.shine.core.common.permission.PermissionStatus
import com.example.shine.core.common.permission.openExactAlarmSettings
import com.example.shine.core.common.permission.rememberPermissionState
import com.example.shine.core.common.util.TimeFormatter
import com.example.shine.core.designsystem.component.ShineTopAppBar
import com.example.shine.core.designsystem.theme.MultiDevicePreviews
import com.example.shine.core.designsystem.theme.ShineTheme
import com.example.shine.core.model.Alarm
import com.example.shine.feature.alarm.components.AlarmEditorBottomSheet
import com.example.shine.feature.alarm.components.AlarmItemCard
import com.example.shine.feature.alarm.components.AlarmPermissionRequiredContent
import java.time.DayOfWeek

@Composable
fun AlarmRoute(
    viewModel: AlarmViewModel,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val notificationPermissionState = rememberPermissionState(AppPermission.PostNotifications)

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshExactAlarmPermission()
    }

    LaunchedEffect(notificationPermissionState.status) {
        if (notificationPermissionState.status == PermissionStatus.Idle) {
            notificationPermissionState.request()
        }
    }

    AlarmScreen(
        uiState = uiState,
        notificationStatus = notificationPermissionState.status,
        onRequestNotificationPermission = {
            if (notificationPermissionState.status == PermissionStatus.PermanentDenied) {
                notificationPermissionState.openSettings()
            } else {
                notificationPermissionState.request()
            }
        },
        onOpenExactAlarmSettings = { context.openExactAlarmSettings() },
        onBack = onBack,
        onSaveAlarm = viewModel::saveAlarm,
        onToggleAlarm = viewModel::toggleAlarm,
        onDeleteAlarm = viewModel::deleteAlarm,
        onClearMessage = viewModel::clearMessage,
        modifier = modifier,
    )
}

@Composable
internal fun AlarmScreen(
    uiState: AlarmUiState,
    onSaveAlarm: (Alarm) -> Unit,
    onToggleAlarm: (String, Boolean) -> Unit,
    onDeleteAlarm: (String) -> Unit,
    modifier: Modifier = Modifier,
    notificationStatus: PermissionStatus = PermissionStatus.Granted,
    onRequestNotificationPermission: () -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onClearMessage: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var deletingAlarmId by rememberSaveable { mutableStateOf<String?>(null) }
    var editorMode by rememberSaveable(stateSaver = AlarmEditorMode.Saver) {
        mutableStateOf(null)
    }
    val locale = LocalLocale.current.platformLocale
    val context = LocalContext.current
    val hasAllPermissions =
        notificationStatus == PermissionStatus.Granted && uiState.canScheduleExactAlarms

    uiState.message?.let { messageText ->
        LaunchedEffect(messageText) {
            snackbarHostState.showSnackbar(messageText.asString(context))
            onClearMessage()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ShineTopAppBar(
                title = stringResource(R.string.alarm_screen_title),
                onBack = onBack,
            )
        },
        bottomBar = {
            BannerAd(modifier = Modifier.navigationBarsPadding())
        },
        floatingActionButton = {
            if (hasAllPermissions) {
                FloatingActionButton(
                    onClick = { editorMode = AlarmEditorMode.Create },
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.alarm_cd_add),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                notificationStatus == PermissionStatus.Idle -> Unit

                notificationStatus != PermissionStatus.Granted -> {
                    AlarmPermissionRequiredContent(
                        title = stringResource(R.string.alarm_notification_permission_title),
                        message = stringResource(R.string.alarm_notification_permission_rationale),
                        actionLabel = stringResource(R.string.alarm_action_allow),
                        onAction = onRequestNotificationPermission,
                    )
                }

                !uiState.canScheduleExactAlarms -> {
                    AlarmPermissionRequiredContent(
                        title = stringResource(R.string.alarm_exact_alarm_permission_title),
                        message = stringResource(R.string.alarm_exact_alarm_permission_message),
                        actionLabel = stringResource(R.string.alarm_action_open_settings),
                        onAction = onOpenExactAlarmSettings,
                    )
                }

                uiState.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                uiState.alarms.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyAlarmsState()
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 88.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(
                            items = uiState.alarms,
                            key = { it.id },
                            contentType = { "alarm_item" },
                        ) { alarm ->
                            AlarmItemCard(
                                alarm = alarm,
                                locale = locale,
                                onClick = { editorMode = AlarmEditorMode.Edit(alarm.id) },
                                onToggle = { enabled -> onToggleAlarm(alarm.id, enabled) },
                                onDeleteClick = { deletingAlarmId = alarm.id },
                            )
                        }
                    }
                }
            }
        }
    }

    if (!hasAllPermissions) return

    deletingAlarmId?.let { id ->
        uiState.alarms.find { it.id == id }
    }?.let { alarm ->
        AlertDialog(
            onDismissRequest = { deletingAlarmId = null },
            title = { Text(stringResource(R.string.alarm_delete_dialog_title)) },
            text = {
                val timeText = TimeFormatter.formatClockTime(alarm.hour, alarm.minute, locale)
                val labelText = alarm.label.ifBlank { stringResource(R.string.alarm_fallback_label) }
                Text(stringResource(R.string.alarm_delete_dialog_message, labelText, timeText))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAlarm(alarm.id)
                        deletingAlarmId = null
                    },
                ) {
                    Text(
                        text = stringResource(R.string.alarm_action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingAlarmId = null }) {
                    Text(stringResource(R.string.alarm_action_cancel))
                }
            },
        )
    }

    editorMode?.let { mode ->
        val editingAlarm = (mode as? AlarmEditorMode.Edit)?.let { edit ->
            uiState.alarms.find { it.id == edit.alarmId }
        }
        key(mode) {
            AlarmEditorBottomSheet(
                initialAlarm = editingAlarm,
                locale = locale,
                onDismiss = { editorMode = null },
                onSave = { alarm ->
                    onSaveAlarm(alarm)
                    editorMode = null
                },
                onDelete = editingAlarm?.let { alarm ->
                    {
                        onDeleteAlarm(alarm.id)
                        editorMode = null
                    }
                },
            )
        }
    }
}

private sealed interface AlarmEditorMode {
    data object Create : AlarmEditorMode
    data class Edit(val alarmId: String) : AlarmEditorMode

    companion object {
        val Saver = Saver<AlarmEditorMode?, String>(
            save = { mode ->
                when (mode) {
                    null -> ""
                    Create -> "create"
                    is Edit -> "edit:${mode.alarmId}"
                }
            },
            restore = { value ->
                when {
                    value.isEmpty() -> null
                    value == "create" -> Create
                    value.startsWith("edit:") -> Edit(value.removePrefix("edit:"))
                    else -> null
                }
            },
        )
    }
}

@Composable
private fun EmptyAlarmsState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Filled.Alarm,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.alarm_empty_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.alarm_empty_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@MultiDevicePreviews
@Composable
private fun AlarmScreenPreview() {
    ShineTheme(dynamicColor = false) {
        AlarmScreen(
            uiState = AlarmUiState(
                isLoading = false,
                alarms = listOf(
                    Alarm(
                        id = "alarm-1",
                        hour = 7,
                        minute = 30,
                        label = "Daily Standup",
                        isEnabled = true,
                        repeatDays = setOf(
                            DayOfWeek.MONDAY,
                            DayOfWeek.TUESDAY,
                            DayOfWeek.WEDNESDAY,
                            DayOfWeek.THURSDAY,
                            DayOfWeek.FRIDAY,
                        ),
                    ),
                    Alarm(
                        id = "alarm-2",
                        hour = 21,
                        minute = 15,
                        label = "Review PRs",
                        isEnabled = false,
                        repeatDays = emptySet(),
                    ),
                ),
            ),
            onBack = {},
            onSaveAlarm = {},
            onToggleAlarm = { _, _ -> },
            onDeleteAlarm = {},
        )
    }
}
