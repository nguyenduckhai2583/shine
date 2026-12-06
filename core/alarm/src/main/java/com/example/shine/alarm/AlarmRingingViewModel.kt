package com.example.shine.alarm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.shine.core.common.util.suspendRunCatching
import com.example.shine.core.data.repository.AlarmRepository
import com.example.shine.core.model.Alarm
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * @property isLoading true until the alarm lookup finishes.
 * @property alarm the alarm being displayed; `null` once loaded means it no longer exists.
 */
data class AlarmRingingUiState(
    val isLoading: Boolean = true,
    val alarm: Alarm? = null,
) {
    val isAlarmMissing: Boolean get() = !isLoading && alarm == null
}

@HiltViewModel
class AlarmRingingViewModel @Inject constructor(
    private val alarmRepository: AlarmRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlarmRingingUiState())
    val uiState: StateFlow<AlarmRingingUiState> = _uiState.asStateFlow()

    private var loadedAlarmId: String? = null
    private var loadJob: Job? = null

    /**
     * Read-only lookup. Safe to call repeatedly (e.g. on every `onCreate` / `onNewIntent`):
     * the same id is only queried once, a different id replaces the previous lookup.
     */
    fun loadAlarm(alarmId: String) {
        if (alarmId == loadedAlarmId) return
        loadedAlarmId = alarmId

        loadJob?.cancel()
        _uiState.update { it.copy(isLoading = true) }
        loadJob = viewModelScope.launch {
            val alarm = suspendRunCatching { alarmRepository.getAlarmById(alarmId) }.getOrNull()
            _uiState.update { it.copy(isLoading = false, alarm = alarm) }
        }
    }
}
