package com.example.shine.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.shine.alarm.model.AlarmSchedule
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class DefaultAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : AlarmScheduler {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(AlarmManager::class.java)

    override fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    override fun schedule(schedule: AlarmSchedule) {
        if (schedule.id.isBlank()) return
        val triggerAtMillis = AlarmTimeCalculator.calculateNextTriggerMillis(schedule)
        val pendingIntent = buildAlarmPendingIntent(
            alarmId = schedule.id,
            action = AlarmConstants.ACTION_ALARM_TRIGGERED,
        )
        scheduleAtMillis(triggerAtMillis, pendingIntent)
    }

    override fun scheduleSnooze(alarmId: String, snoozeMinutes: Int) {
        if (alarmId.isBlank()) return
        val triggerAtMillis = AlarmTimeCalculator.calculateSnoozeTriggerMillis(
            nowMillis = System.currentTimeMillis(),
            snoozeMinutes = snoozeMinutes,
        )
        val pendingIntent = buildAlarmPendingIntent(
            alarmId = alarmId,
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
            val showIntent = PendingIntent.getActivity(
                context,
                0,
                buildShowAlarmsIntent(),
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

    private fun buildShowAlarmsIntent(): Intent {
        val actionIntent = Intent(AlarmConstants.ACTION_SHOW_ALARMS).apply {
            setPackage(context.packageName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        if (context.packageManager.resolveActivity(actionIntent, 0) != null) {
            return actionIntent
        }
        return context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            ?: actionIntent
    }

    private fun cancelPendingIntent(alarmId: String, action: String) {
        val intent = Intent(action).apply {
            setPackage(context.packageName)
        }
        val existing = PendingIntent.getBroadcast(
            context,
            alarmId.hashCode(),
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
        val intent = Intent(action).apply {
            setPackage(context.packageName)
            putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
        }
        return PendingIntent.getBroadcast(
            context,
            alarmId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
