package com.example.shine.alarm

import android.net.Uri
import androidx.core.net.toUri

object AlarmConstants {
    const val ACTION_ALARM_TRIGGERED = "com.example.shine.alarm.ACTION_ALARM_TRIGGERED"
    const val ACTION_ALARM_SNOOZE_TRIGGERED = "com.example.shine.alarm.ACTION_ALARM_SNOOZE_TRIGGERED"
    const val ACTION_START_RINGING = "com.example.shine.alarm.ACTION_START_RINGING"
    const val ACTION_STOP_ALARM = "com.example.shine.alarm.ACTION_STOP_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.example.shine.alarm.ACTION_SNOOZE_ALARM"

    /**
     * App-internal broadcast sent by `AlarmRingingService` when it is destroyed, so that
     * `AlarmRingingActivity` knows the alarm stopped ringing and can close itself.
     */
    const val ACTION_RINGING_STOPPED = "com.example.shine.alarm.ACTION_RINGING_STOPPED"

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"

    /**
     * Deep link opened by the system when the user taps the "next alarm" indicator
     * (see `AlarmManager.AlarmClockInfo.showIntent`). The app module registers a matcher
     * and an intent-filter for this URI, so this module never references `MainActivity`.
     */
    const val OPEN_ALARMS_URI = "shine://alarms"

    const val NOTIFICATION_CHANNEL_ID = "shine_alarms"
    const val RINGING_NOTIFICATION_ID = 41001

    /** How long an alarm rings before it is silenced and automatically snoozed. */
    const val RINGING_TIMEOUT_MS = 5 * 60 * 1000L

    fun alarmDataUri(alarmId: String): Uri = "shine://alarm/${Uri.encode(alarmId)}".toUri()
}
