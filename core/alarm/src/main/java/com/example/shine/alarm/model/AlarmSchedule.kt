package com.example.shine.alarm.model

import java.time.DayOfWeek

data class AlarmSchedule(
    val id: String,
    val hour: Int,
    val minute: Int,
    val repeatDays: Set<DayOfWeek> = emptySet(),
)
