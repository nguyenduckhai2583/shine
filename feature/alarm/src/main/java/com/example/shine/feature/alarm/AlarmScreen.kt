package com.example.shine.feature.alarm

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shine.core.common.permission.AppPermission
import com.example.shine.core.common.permission.PermissionStatus
import com.example.shine.core.common.permission.rememberPermissionState
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.designsystem.component.ShineTopAppBar
import com.example.shine.core.designsystem.theme.MultiDevicePreviews
import com.example.shine.core.designsystem.theme.ShineTheme
import com.example.shine.core.designsystem.util.TimeFormatter
import com.example.shine.core.model.Alarm
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

private val dayOfWeekSetSaver = listSaver(
    save = { days: Set<DayOfWeek> -> days.map { it.value } },
) { values ->
    values.map { DayOfWeek.of(it) }.toSet()
}

@Composable
fun AlarmRoute(
    viewModel: AlarmViewModel,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val notificationPermissionState = rememberPermissionState(AppPermission.PostNotifications)
    var showNotificationPermissionDialog by rememberSaveable { mutableStateOf(false) }

    fun ensureNotificationPermission() {
        when (notificationPermissionState.status) {
            PermissionStatus.Granted -> Unit
            PermissionStatus.Idle -> notificationPermissionState.request()
            PermissionStatus.Denied,
            PermissionStatus.PermanentDenied,
            -> showNotificationPermissionDialog = true
        }
    }

    AlarmScreen(
        uiState = uiState,
        onBack = onBack,
        onSaveAlarm = { alarm ->
            ensureNotificationPermission()
            viewModel.saveAlarm(alarm)
        },
        onToggleAlarm = { alarmId, isEnabled ->
            if (isEnabled) {
                ensureNotificationPermission()
            }
            viewModel.toggleAlarm(alarmId, isEnabled)
        },
        onDeleteAlarm = viewModel::deleteAlarm,
        onClearMessage = viewModel::clearMessage,
        modifier = modifier,
    )

    if (showNotificationPermissionDialog && notificationPermissionState.status != PermissionStatus.Granted) {
        val isPermanent = notificationPermissionState.status == PermissionStatus.PermanentDenied
        AlertDialog(
            onDismissRequest = { showNotificationPermissionDialog = false },
            title = { Text(stringResource(R.string.alarm_notification_permission_title)) },
            text = {
                Text(
                    stringResource(
                        if (isPermanent) {
                            R.string.alarm_notification_permission_settings_message
                        } else {
                            R.string.alarm_notification_permission_rationale
                        },
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNotificationPermissionDialog = false
                        if (isPermanent) {
                            notificationPermissionState.openSettings()
                        } else {
                            notificationPermissionState.request()
                        }
                    },
                ) {
                    Text(
                        stringResource(
                            if (isPermanent) {
                                R.string.alarm_action_open_settings
                            } else {
                                R.string.alarm_action_allow
                            },
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotificationPermissionDialog = false }) {
                    Text(stringResource(R.string.alarm_action_cancel))
                }
            },
        )
    }
}

@Composable
fun AlarmScreen(
    uiState: AlarmUiState,
    onSaveAlarm: (Alarm) -> Unit,
    onToggleAlarm: (String, Boolean) -> Unit,
    onDeleteAlarm: (String) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onClearMessage: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var alarmPendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var isEditorVisible by rememberSaveable { mutableStateOf(false) }
    var editingAlarmId by rememberSaveable { mutableStateOf<String?>(null) }
    val locale = LocalLocale.current.platformLocale
    val context = LocalContext.current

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
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingAlarmId = null
                    isEditorVisible = true
                },
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.alarm_cd_add),
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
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
                                onClick = {
                                    editingAlarmId = alarm.id
                                    isEditorVisible = true
                                },
                                onToggle = { enabled -> onToggleAlarm(alarm.id, enabled) },
                                onDeleteClick = { alarmPendingDeleteId = alarm.id },
                            )
                        }
                    }
                }
            }
        }
    }

    val alarmPendingDelete = alarmPendingDeleteId?.let { id ->
        uiState.alarms.find { it.id == id }
    }
    alarmPendingDelete?.let { alarm ->
        AlertDialog(
            onDismissRequest = { alarmPendingDeleteId = null },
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
                        alarmPendingDeleteId = null
                    },
                ) {
                    Text(
                        text = stringResource(R.string.alarm_action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { alarmPendingDeleteId = null }) {
                    Text(stringResource(R.string.alarm_action_cancel))
                }
            },
        )
    }

    if (isEditorVisible) {
        val editingAlarm = editingAlarmId?.let { id ->
            uiState.alarms.find { it.id == id }
        }
        key(editingAlarmId) {
            AlarmEditorBottomSheet(
                initialAlarm = editingAlarm,
                locale = locale,
                onDismiss = {
                    isEditorVisible = false
                    editingAlarmId = null
                },
                onSave = { alarm ->
                    onSaveAlarm(alarm)
                    isEditorVisible = false
                    editingAlarmId = null
                },
                onDelete = editingAlarm?.let { alarm ->
                    {
                        onDeleteAlarm(alarm.id)
                        isEditorVisible = false
                        editingAlarmId = null
                    }
                },
            )
        }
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

@Composable
private fun AlarmItemCard(
    alarm: Alarm,
    locale: Locale,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentAlpha = if (alarm.isEnabled) 1f else 0.55f
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = TimeFormatter.formatClockTime(alarm.hour, alarm.minute, locale),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                )
                if (alarm.label.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = alarm.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatRepeatDays(alarm.repeatDays, locale).asString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                )
            }

            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.alarm_cd_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Switch(
                checked = alarm.isEnabled,
                onCheckedChange = onToggle,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmEditorBottomSheet(
    initialAlarm: Alarm?,
    locale: Locale,
    onDismiss: () -> Unit,
    onSave: (Alarm) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val defaultTime = remember { LocalTime.now() }
    val timePickerState = rememberTimePickerState(
        initialHour = initialAlarm?.hour ?: defaultTime.hour,
        initialMinute = initialAlarm?.minute ?: defaultTime.minute,
        is24Hour = true,
    )
    val labelState = rememberTextFieldState(initialText = initialAlarm?.label.orEmpty())
    var repeatDays by rememberSaveable(stateSaver = dayOfWeekSetSaver) {
        mutableStateOf(initialAlarm?.repeatDays.orEmpty())
    }
    var useKeyboardInput by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (initialAlarm != null) {
                            R.string.alarm_editor_title_edit
                        } else {
                            R.string.alarm_editor_title_new
                        },
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                    Icon(
                        imageVector = if (useKeyboardInput) {
                            Icons.Filled.AccessTime
                        } else {
                            Icons.Filled.Keyboard
                        },
                        contentDescription = stringResource(
                            if (useKeyboardInput) {
                                R.string.alarm_cd_switch_clock_dial
                            } else {
                                R.string.alarm_cd_switch_keyboard_input
                            },
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (useKeyboardInput) {
                TimeInput(state = timePickerState)
            } else {
                TimePicker(state = timePickerState)
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                state = labelState,
                label = { Text(stringResource(R.string.alarm_editor_label)) },
                placeholder = { Text(stringResource(R.string.alarm_editor_label_placeholder)) },
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.alarm_editor_repeat),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    DayOfWeek.entries.forEach { day ->
                        val selected = day in repeatDays
                        DayChip(
                            label = day.getDisplayName(TextStyle.NARROW, locale),
                            selected = selected,
                            onClick = {
                                repeatDays = if (selected) repeatDays - day else repeatDays + day
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(
                            text = stringResource(R.string.alarm_action_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.alarm_action_cancel))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        onSave(
                            Alarm(
                                id = initialAlarm?.id ?: UUID.randomUUID().toString(),
                                hour = timePickerState.hour,
                                minute = timePickerState.minute,
                                label = labelState.text.toString().trim(),
                                isEnabled = true,
                                repeatDays = repeatDays,
                            ),
                        )
                    },
                ) {
                    Text(stringResource(R.string.alarm_action_save))
                }
            }
        }
    }
}

@Composable
private fun DayChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(containerColor)
            .then(
                if (!selected) {
                    Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                    )
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
        )
    }
}

internal fun formatRepeatDays(
    days: Set<DayOfWeek>,
    locale: Locale = Locale.getDefault(),
): UiText {
    if (days.isEmpty()) return UiText.Resource(R.string.alarm_repeat_once)
    if (days.size == DayOfWeek.entries.size) return UiText.Resource(R.string.alarm_repeat_every_day)
    val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )
    if (days == weekdays) return UiText.Resource(R.string.alarm_repeat_weekdays)
    val weekends = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
    if (days == weekends) return UiText.Resource(R.string.alarm_repeat_weekends)

    val formatted = DayOfWeek.entries
        .filter { it in days }
        .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, locale) }
    return UiText.Raw(formatted)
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
