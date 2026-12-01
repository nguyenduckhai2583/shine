package com.example.shine.alarm

import android.net.Uri
import androidx.core.net.toUri

object AlarmConstants {
    const val ACTION_ALARM_TRIGGERED = "com.example.shine.alarm.ACTION_ALARM_TRIGGERED"
    const val ACTION_ALARM_SNOOZE_TRIGGERED = "com.example.shine.alarm.ACTION_ALARM_SNOOZE_TRIGGERED"
    const val ACTION_START_RINGING = "com.example.shine.alarm.ACTION_START_RINGING"
    const val ACTION_STOP_ALARM = "com.example.shine.alarm.ACTION_STOP_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.example.shine.alarm.ACTION_SNOOZE_ALARM"

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    const val EXTRA_ALARM_HOUR = "extra_alarm_hour"
    const val EXTRA_ALARM_MINUTE = "extra_alarm_minute"
    const val EXTRA_OPEN_ALARMS = "extra_open_alarms"

    const val NOTIFICATION_CHANNEL_ID = "shine_alarms"
    const val RINGING_NOTIFICATION_ID = 41001

    fun alarmDataUri(alarmId: String): Uri = "shine://alarm/${Uri.encode(alarmId)}".toUri()
}
