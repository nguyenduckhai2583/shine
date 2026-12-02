package com.example.shine.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.shine.core.common.di.ApplicationScope
import com.example.shine.core.common.di.IoDispatcher
import com.example.shine.core.common.util.suspendRunCatching
import com.example.shine.core.data.repository.AlarmRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var alarmRepository: AlarmRepository

    @Inject
    lateinit var ringingStateHolder: AlarmRingingStateHolder

    @Inject
    lateinit var notificationHelper: AlarmNotificationHelper

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            AlarmConstants.ACTION_ALARM_TRIGGERED ->
                handleAlarmTriggered(context, intent, isSnooze = false)
            AlarmConstants.ACTION_ALARM_SNOOZE_TRIGGERED ->
                handleAlarmTriggered(context, intent, isSnooze = true)
            AlarmConstants.ACTION_STOP_ALARM ->
                handleStopAlarm(context)
            AlarmConstants.ACTION_SNOOZE_ALARM ->
                handleSnoozeAlarm(context, intent)
        }
    }

    private fun handleAlarmTriggered(context: Context, intent: Intent, isSnooze: Boolean) {
        val alarmId = intent.getStringExtra(AlarmConstants.EXTRA_ALARM_ID).orEmpty()
        if (alarmId.isBlank()) return

        val pendingResult = goAsync()
        applicationScope.launch(ioDispatcher) {
            try {
                suspendRunCatching {
                    val alarm = alarmRepository.handleAlarmTriggered(alarmId, isSnooze) ?: return@suspendRunCatching
                    ContextCompat.startForegroundService(
                        context,
                        AlarmRingingService.startIntent(context, alarm.toRingingInfo()),
                    )
                }.onFailure { error ->
                    Log.e(TAG, "Failed to handle triggered alarm id=$alarmId", error)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleStopAlarm(context: Context) {
        ringingStateHolder.clear()
        context.stopService(Intent(context, AlarmRingingService::class.java))
        notificationHelper.cancelRingingNotification()
    }

    private fun handleSnoozeAlarm(context: Context, intent: Intent) {
        val alarmId = intent.getStringExtra(AlarmConstants.EXTRA_ALARM_ID)
            ?.takeIf { it.isNotBlank() }
            ?: ringingStateHolder.ringingAlarm.value?.alarmId.orEmpty()

        handleStopAlarm(context)
        if (alarmId.isBlank()) return

        val pendingResult = goAsync()
        applicationScope.launch(ioDispatcher) {
            try {
                suspendRunCatching {
                    alarmRepository.snoozeAlarm(alarmId)
                }.onFailure { error ->
                    Log.e(TAG, "Failed to snooze alarm id=$alarmId", error)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "AlarmReceiver"

        fun stopIntent(context: Context, alarmId: String): Intent =
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmConstants.ACTION_STOP_ALARM
                data = AlarmConstants.alarmDataUri(alarmId)
                putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
            }

        fun snoozeIntent(context: Context, alarmId: String): Intent =
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmConstants.ACTION_SNOOZE_ALARM
                data = AlarmConstants.alarmDataUri(alarmId)
                putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
            }
    }
}
