package com.example.shine.core.model

import java.time.DayOfWeek
import java.util.UUID

data class Alarm(
    val id: String = UUID.randomUUID().toString(),
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val isEnabled: Boolean = true,
    val repeatDays: Set<DayOfWeek> = emptySet(),
) {
    val isRepeating: Boolean
        get() = repeatDays.isNotEmpty()
}
