package com.example.shine.feature.alarm.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.ServiceCompat
import com.example.shine.alarm.AlarmAudioPlayer
import com.example.shine.alarm.AlarmConstants
import com.example.shine.alarm.AlarmVibrator
import com.example.shine.core.common.di.MainDispatcher
import com.example.shine.core.common.util.suspendRunCatching
import com.example.shine.core.data.repository.AlarmRepository
import com.example.shine.feature.alarm.utils.AlarmServiceConstants
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@AndroidEntryPoint
class AlarmRingingService : Service() {

    @Inject
    lateinit var notificationHelper: AlarmNotificationHelper

    @Inject
    lateinit var alarmRepository: AlarmRepository

    @Inject
    lateinit var alarmAudioPlayer: AlarmAudioPlayer

    @Inject
    lateinit var alarmVibrator: AlarmVibrator

    @Inject
    @MainDispatcher
    lateinit var mainDispatcher: CoroutineDispatcher

    private var serviceScope: CoroutineScope? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var autoSnoozeJob: Job? = null
    private var handleTriggerJob: Job? = null
    private var currentAlarmId: String? = null

    override fun onCreate() {
        super.onCreate()
        serviceScope = CoroutineScope(SupervisorJob() + mainDispatcher)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            AlarmServiceConstants.ACTION_START_RINGING -> startRinging(intent, startId)
            else -> stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private fun startRinging(intent: Intent, startId: Int) {
        val alarmId = intent.getStringExtra(AlarmConstants.EXTRA_ALARM_ID).orEmpty()
        val isSnooze = intent.getBooleanExtra(AlarmServiceConstants.EXTRA_IS_SNOOZE, false)

        if (alarmId.isNotBlank()) {
            currentAlarmId = alarmId
            alarmRepository.markAlarmRinging(alarmId)
        }

        val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(
                this,
                AlarmServiceConstants.RINGING_NOTIFICATION_ID,
                notificationHelper.buildInitialRingingNotification(alarmId),
                foregroundServiceType,
            )
        } catch (e: Exception) {
            currentAlarmId?.let { alarmRepository.clearAlarmRinging(it) }
            currentAlarmId = null
            stopSelf(startId)
            throw e
        }

        if (alarmId.isBlank()) {
            stopRingingAndSelf(startId)
            return
        }

        acquireWakeLock()
        alarmAudioPlayer.start()
        alarmVibrator.start()
        scheduleAutoSnooze(alarmId, startId)
        handleTrigger(alarmId, isSnooze, startId)
    }

    private fun handleTrigger(alarmId: String, isSnooze: Boolean, startId: Int) {
        handleTriggerJob?.cancel()
        handleTriggerJob = serviceScope?.launch {
            val result = withContext(NonCancellable) {
                suspendRunCatching { alarmRepository.handleAlarmTriggered(alarmId, isSnooze) }
            }
            result
                .onSuccess { alarm ->
                    if (alarm == null) {
                        stopRingingAndSelf(startId)
                    } else {
                        notificationHelper.updateRingingNotification(alarm)
                    }
                }
                .onFailure { error ->
                    Log.e(TAG, "Failed to handle triggered alarm id=$alarmId", error)
                }
        }
    }

    private fun stopRingingAndSelf(startId: Int) {
        stopRingingResources()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelfResult(startId)
    }

    private fun acquireWakeLock() {
        releaseWakeLock()
        val powerManager = getSystemService(PowerManager::class.java) ?: return
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Shine:AlarmRingingWakeLock",
        ).apply {
            acquire(AlarmServiceConstants.RINGING_TIMEOUT_MS)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    /**
     * If the user neither snoozes nor dismisses within [AlarmServiceConstants.RINGING_TIMEOUT_MS],
     * silence the alarm and snooze it. The snoozed alarm triggers this service again, so it keeps
     * repeating until the user reacts. Manual snooze/dismiss destroys the service first, which
     * cancels this job.
     */
    private fun scheduleAutoSnooze(alarmId: String, startId: Int) {
        autoSnoozeJob?.cancel()
        autoSnoozeJob = serviceScope?.launch {
            delay(AlarmServiceConstants.RINGING_TIMEOUT_MS.milliseconds)
            withContext(NonCancellable) {
                alarmRepository.snoozeAlarm(alarmId)
            }
            stopRingingAndSelf(startId)
        }
    }

    private fun stopRingingResources() {
        autoSnoozeJob?.cancel()
        autoSnoozeJob = null
        alarmAudioPlayer.stop()
        alarmVibrator.stop()
        releaseWakeLock()
    }

    override fun onDestroy() {
        stopRingingResources()
        serviceScope?.cancel()
        serviceScope = null
        currentAlarmId?.let { alarmRepository.clearAlarmRinging(it) }
        currentAlarmId = null
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AlarmRingingService"

        fun startIntent(context: Context, alarmId: String, isSnooze: Boolean): Intent =
            Intent(context, AlarmRingingService::class.java).apply {
                action = AlarmServiceConstants.ACTION_START_RINGING
                putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmServiceConstants.EXTRA_IS_SNOOZE, isSnooze)
            }
    }
}
