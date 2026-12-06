package com.example.shine.feature.alarm

import com.example.shine.core.common.ui.UiText
import com.example.shine.core.model.Alarm

data class AlarmUiState(
    val alarms: List<Alarm> = emptyList(),
    val isLoading: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val message: UiText? = null,
)
