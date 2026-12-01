package com.example.shine.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import com.example.shine.core.common.di.MainDispatcher
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@AndroidEntryPoint
class AlarmRingingService : Service() {

    @Inject
    lateinit var notificationHelper: AlarmNotificationHelper

    @Inject
    lateinit var ringingStateHolder: AlarmRingingStateHolder

    @Inject
    lateinit var alarmAudioPlayer: AlarmAudioPlayer

    @Inject
    lateinit var alarmVibrator: AlarmVibrator

    @Inject
    @MainDispatcher
    lateinit var mainDispatcher: CoroutineDispatcher

    private var serviceScope: CoroutineScope? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var autoStopJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        serviceScope = CoroutineScope(SupervisorJob() + mainDispatcher)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            AlarmConstants.ACTION_START_RINGING -> startRinging(intent, startId)
            else -> {
                if (ringingStateHolder.ringingAlarm.value == null) {
                    stopSelf(startId)
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun startRinging(intent: Intent, startId: Int) {
        val info = intent.toRingingInfo()
        val notification = notificationHelper.buildRingingNotification(info)

        val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ringingStateHolder.setRinging(info)
        try {
            ServiceCompat.startForeground(
                this,
                AlarmConstants.RINGING_NOTIFICATION_ID,
                notification,
                foregroundServiceType,
            )
        } catch (e: Exception) {
            ringingStateHolder.clear()
            stopSelf(startId)
            throw e
        }

        acquireWakeLock()
        alarmAudioPlayer.start()
        alarmVibrator.start()
        scheduleAutoStop(startId)
    }

    private fun stopRingingAndSelf(startId: Int) {
        stopRingingResources()
        ringingStateHolder.clear()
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
            acquire(AUTO_STOP_TIMEOUT_MS)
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

    private fun scheduleAutoStop(startId: Int) {
        autoStopJob?.cancel()
        autoStopJob = serviceScope?.launch {
            delay(AUTO_STOP_TIMEOUT_MS.milliseconds)
            stopRingingAndSelf(startId)
        }
    }

    private fun stopRingingResources() {
        autoStopJob?.cancel()
        autoStopJob = null
        alarmAudioPlayer.stop()
        alarmVibrator.stop()
        releaseWakeLock()
    }

    override fun onDestroy() {
        stopRingingResources()
        ringingStateHolder.clear()
        serviceScope?.cancel()
        serviceScope = null
        super.onDestroy()
    }

    companion object {
        private const val AUTO_STOP_TIMEOUT_MS = 10 * 60 * 1000L

        fun startIntent(context: Context, info: RingingAlarmInfo): Intent =
            Intent(context, AlarmRingingService::class.java).apply {
                action = AlarmConstants.ACTION_START_RINGING
                putRingingInfo(info)
            }
    }
}
