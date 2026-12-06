package com.example.shine.feature.alarm

import androidx.lifecycle.viewModelScope
import com.example.shine.core.common.base.BaseViewModel
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.data.repository.AlarmRepository
import com.example.shine.core.model.Alarm
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class AlarmViewModel @Inject constructor(
    private val alarmRepository: AlarmRepository,
) : BaseViewModel() {

    private val canScheduleExactAlarms = MutableStateFlow(alarmRepository.canScheduleExactAlarms())
    private val message = MutableStateFlow<UiText?>(null)

    val uiState: StateFlow<AlarmUiState> = combine(
        alarmRepository.observeAlarms(),
        canScheduleExactAlarms,
        message,
    ) { alarms, canScheduleExact, currentMessage ->
        AlarmUiState(
            alarms = alarms,
            isLoading = false,
            canScheduleExactAlarms = canScheduleExact,
            message = currentMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AlarmUiState(
            canScheduleExactAlarms = canScheduleExactAlarms.value,
        ),
    )

    fun refreshExactAlarmPermission() {
        canScheduleExactAlarms.value = alarmRepository.canScheduleExactAlarms()
    }

    fun saveAlarm(alarm: Alarm) {
        val normalizedAlarm = alarm.copy(
            label = alarm.label.trim(),
            isEnabled = true,
        )
        execute(
            task = { alarmRepository.saveAlarm(normalizedAlarm) },
            onError = { error -> message.value = error },
        )
    }

    fun toggleAlarm(alarmId: String, isEnabled: Boolean) {
        execute(
            task = { alarmRepository.toggleAlarm(alarmId, isEnabled) },
            onError = { error -> message.value = error },
        )
    }

    fun deleteAlarm(alarmId: String) {
        execute(
            task = { alarmRepository.deleteAlarm(alarmId) },
            onError = { error -> message.value = error },
        )
    }

    fun clearMessage() {
        message.value = null
    }
}
