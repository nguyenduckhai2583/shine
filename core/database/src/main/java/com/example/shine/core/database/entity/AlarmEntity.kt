package com.example.shine.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.shine.core.model.Alarm
import java.time.DayOfWeek

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey
    val id: String,
    val hour: Int,
    val minute: Int,
    val label: String,
    val isEnabled: Boolean,
    val repeatDaysBitmask: Int,
)

fun AlarmEntity.toDomain(): Alarm = Alarm(
    id = id,
    hour = hour,
    minute = minute,
    label = label,
    isEnabled = isEnabled,
    repeatDays = bitmaskToDays(repeatDaysBitmask),
)

fun Alarm.toEntity(): AlarmEntity = AlarmEntity(
    id = id,
    hour = hour,
    minute = minute,
    label = label,
    isEnabled = isEnabled,
    repeatDaysBitmask = daysToBitmask(repeatDays),
)

private fun daysToBitmask(days: Set<DayOfWeek>): Int {
    var mask = 0
    for (day in days) {
        mask = mask or (1 shl (day.value - 1))
    }
    return mask
}

private fun bitmaskToDays(bitmask: Int): Set<DayOfWeek> {
    if (bitmask == 0) return emptySet()
    val days = mutableSetOf<DayOfWeek>()
    for (day in DayOfWeek.entries) {
        if ((bitmask and (1 shl (day.value - 1))) != 0) {
            days.add(day)
        }
    }
    return days
}
