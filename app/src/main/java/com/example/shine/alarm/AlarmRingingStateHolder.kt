package com.example.shine.alarm

import android.content.Intent
import com.example.shine.core.model.Alarm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class RingingAlarmInfo(
    val alarmId: String,
    val label: String,
    val hour: Int,
    val minute: Int,
)

fun Alarm.toRingingInfo(): RingingAlarmInfo = RingingAlarmInfo(
    alarmId = id,
    label = label,
    hour = hour,
    minute = minute,
)

fun Intent.putRingingInfo(info: RingingAlarmInfo): Intent = apply {
    putExtra(AlarmConstants.EXTRA_ALARM_ID, info.alarmId)
    putExtra(AlarmConstants.EXTRA_ALARM_LABEL, info.label)
    putExtra(AlarmConstants.EXTRA_ALARM_HOUR, info.hour)
    putExtra(AlarmConstants.EXTRA_ALARM_MINUTE, info.minute)
}

fun Intent?.toRingingInfo(): RingingAlarmInfo = RingingAlarmInfo(
    alarmId = this?.getStringExtra(AlarmConstants.EXTRA_ALARM_ID).orEmpty(),
    label = this?.getStringExtra(AlarmConstants.EXTRA_ALARM_LABEL).orEmpty(),
    hour = this?.getIntExtra(AlarmConstants.EXTRA_ALARM_HOUR, 0) ?: 0,
    minute = this?.getIntExtra(AlarmConstants.EXTRA_ALARM_MINUTE, 0) ?: 0,
)

@Singleton
class AlarmRingingStateHolder @Inject constructor() {
    private val _ringingAlarm = MutableStateFlow<RingingAlarmInfo?>(null)
    val ringingAlarm: StateFlow<RingingAlarmInfo?> = _ringingAlarm.asStateFlow()

    fun setRinging(info: RingingAlarmInfo) {
        _ringingAlarm.value = info
    }

    fun clear() {
        _ringingAlarm.value = null
    }
}
