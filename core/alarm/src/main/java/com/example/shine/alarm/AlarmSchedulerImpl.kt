package com.example.shine.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.net.toUri
import com.example.shine.core.data.alarm.AlarmScheduler
import com.example.shine.core.data.alarm.AlarmTimeCalculator
import com.example.shine.core.model.Alarm
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlarmSchedulerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : AlarmScheduler {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(AlarmManager::class.java)

    override fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    override fun schedule(alarm: Alarm) {
        if (!alarm.isEnabled || alarm.id.isBlank()) return
        val triggerAtMillis = AlarmTimeCalculator.calculateNextTriggerMillis(alarm)
        val pendingIntent = buildAlarmPendingIntent(
            alarmId = alarm.id,
            action = AlarmConstants.ACTION_ALARM_TRIGGERED,
        )
        scheduleAtMillis(triggerAtMillis, pendingIntent)
    }

    override fun scheduleSnooze(alarm: Alarm, snoozeMinutes: Int) {
        if (alarm.id.isBlank()) return
        val triggerAtMillis = AlarmTimeCalculator.calculateSnoozeTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            snoozeMinutes = snoozeMinutes,
        )
        val pendingIntent = buildAlarmPendingIntent(
            alarmId = alarm.id,
            action = AlarmConstants.ACTION_ALARM_SNOOZE_TRIGGERED,
        )
        scheduleAtMillis(triggerAtMillis, pendingIntent)
    }

    override fun cancel(alarmId: String) {
        if (alarmId.isBlank()) return
        cancelPendingIntent(
            alarmId = alarmId,
            action = AlarmConstants.ACTION_ALARM_TRIGGERED,
        )
        cancelPendingIntent(
            alarmId = alarmId,
            action = AlarmConstants.ACTION_ALARM_SNOOZE_TRIGGERED,
        )
    }

    private fun scheduleAtMillis(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        if (canScheduleExactAlarms()) {
            // Opens the alarm list via the app's deep link handling; setPackage keeps the
            // implicit intent from being resolved by any other application.
            val showIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(Intent.ACTION_VIEW, AlarmConstants.OPEN_ALARMS_URI.toUri()).apply {
                    setPackage(context.packageName)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            try {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    pendingIntent,
                )
                return
            } catch (_: SecurityException) {
                // Exact alarm permission was revoked at runtime; fall back to inexact alarm.
            }
        }
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent,
        )
    }

    private fun cancelPendingIntent(alarmId: String, action: String) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
            this.data = AlarmConstants.alarmDataUri(alarmId)
        }
        val existing = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    private fun buildAlarmPendingIntent(
        alarmId: String,
        action: String,
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
            this.data = AlarmConstants.alarmDataUri(alarmId)
            putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
