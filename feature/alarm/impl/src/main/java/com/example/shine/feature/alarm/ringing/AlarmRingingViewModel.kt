package com.example.shine.feature.alarm.ringing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.shine.core.common.util.suspendRunCatching
import com.example.shine.core.data.repository.AlarmRepository
import com.example.shine.core.model.Alarm
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * @property isLoading true until the alarm lookup finishes.
 * @property alarm the alarm being displayed; `null` once loaded means it no longer exists.
 * @property isRingingStopped true when no alarm is actively ringing in the service.
 */
data class AlarmRingingUiState(
    val isLoading: Boolean = true,
    val alarm: Alarm? = null,
    val isRingingStopped: Boolean = false,
) {
    val shouldClose: Boolean
        get() = isRingingStopped || ((!isLoading) && (alarm == null))
}

@HiltViewModel
class AlarmRingingViewModel @Inject constructor(
    private val alarmRepository: AlarmRepository,
) : ViewModel() {

    private val alarmState = MutableStateFlow<Pair<Boolean, Alarm?>>(true to null)
    private var loadedAlarmId: String? = null
    private var loadJob: Job? = null

    val uiState: StateFlow<AlarmRingingUiState> = combine(
        alarmState,
        alarmRepository.observeRingingAlarmId(),
    ) { (isLoading, alarm), ringingAlarmId ->
        AlarmRingingUiState(
            isLoading = isLoading,
            alarm = alarm,
            isRingingStopped = ringingAlarmId == null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AlarmRingingUiState(
            isRingingStopped = alarmRepository.observeRingingAlarmId().value == null,
        ),
    )

    /**
     * Read-only lookup. Safe to call repeatedly (e.g. on every `onCreate` / `onNewIntent`):
     * the same id is only queried once, a different id replaces the previous lookup.
     */
    fun loadAlarm(alarmId: String) {
        if (alarmId == loadedAlarmId) return
        loadedAlarmId = alarmId

        loadJob?.cancel()
        alarmState.value = true to null
        loadJob = viewModelScope.launch {
            val alarm = suspendRunCatching { alarmRepository.getAlarmById(alarmId) }.getOrNull()
            alarmState.value = false to alarm
        }
    }
}
