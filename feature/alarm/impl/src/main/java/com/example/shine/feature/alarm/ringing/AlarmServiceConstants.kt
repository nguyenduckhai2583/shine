package com.example.shine.feature.alarm.ringing

internal object AlarmServiceConstants {
    const val ACTION_START_RINGING = "com.example.shine.feature.alarm.ACTION_START_RINGING"
    const val ACTION_STOP_ALARM = "com.example.shine.feature.alarm.ACTION_STOP_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.example.shine.feature.alarm.ACTION_SNOOZE_ALARM"

    const val EXTRA_IS_SNOOZE = "extra_is_snooze"

    const val NOTIFICATION_CHANNEL_ID = "shine_alarms"
    const val RINGING_NOTIFICATION_ID = 41001

    /** How long an alarm rings before it is silenced and automatically snoozed. */
    const val RINGING_TIMEOUT_MS = 5 * 60 * 1000L
}
