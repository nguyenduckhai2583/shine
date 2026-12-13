package com.example.shine.feature.alarm.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.shine.alarm.AlarmConstants
import com.example.shine.core.common.di.ApplicationScope
import com.example.shine.core.common.di.IoDispatcher
import com.example.shine.core.common.util.suspendRunCatching
import com.example.shine.core.data.repository.AlarmRepository
import com.example.shine.feature.alarm.ringing.AlarmNotificationHelper
import com.example.shine.feature.alarm.ringing.AlarmRingingService
import com.example.shine.feature.alarm.ringing.AlarmServiceConstants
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
                startRinging(context, intent, isSnooze = false)

            AlarmConstants.ACTION_ALARM_SNOOZE_TRIGGERED ->
                startRinging(context, intent, isSnooze = true)

            AlarmServiceConstants.ACTION_STOP_ALARM ->
                handleStopAlarm(context)

            AlarmServiceConstants.ACTION_SNOOZE_ALARM ->
                handleSnoozeAlarm(context, intent)
        }
    }

    /**
     * Only forwards the alarm id: the service loads the alarm and handles the trigger itself,
     * so no database work happens inside this broadcast.
     */
    private fun startRinging(context: Context, intent: Intent, isSnooze: Boolean) {
        val alarmId = intent.getStringExtra(AlarmConstants.EXTRA_ALARM_ID).orEmpty()
        if (alarmId.isBlank()) return

        runCatching {
            ContextCompat.startForegroundService(
                context,
                AlarmRingingService.startIntent(context, alarmId, isSnooze),
            )
        }.onFailure { error ->
            Log.e(TAG, "Failed to start ringing service for alarm id=$alarmId", error)
        }
    }

    private fun handleStopAlarm(context: Context) {
        context.stopService(Intent(context, AlarmRingingService::class.java))
        notificationHelper.cancelRingingNotification()
    }

    private fun handleSnoozeAlarm(context: Context, intent: Intent) {
        val alarmId = intent.getStringExtra(AlarmConstants.EXTRA_ALARM_ID).orEmpty()

        handleStopAlarm(context)
        if (alarmId.isBlank()) return

        val pendingResult = goAsync()
        applicationScope.launch(ioDispatcher) {
            try {
                suspendRunCatching { alarmRepository.snoozeAlarm(alarmId) }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "AlarmReceiver"

        fun stopIntent(context: Context, alarmId: String): Intent =
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmServiceConstants.ACTION_STOP_ALARM
                putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
            }

        fun snoozeIntent(context: Context, alarmId: String): Intent =
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmServiceConstants.ACTION_SNOOZE_ALARM
                putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
            }
    }
}
