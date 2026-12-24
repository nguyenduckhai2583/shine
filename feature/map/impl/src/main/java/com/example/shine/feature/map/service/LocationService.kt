package com.example.shine.feature.map.service

import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.example.shine.core.data.repository.LocationRepository
import com.example.shine.feature.map.MapConstants
import com.example.shine.feature.map.utils.LocationServiceConstants
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

@AndroidEntryPoint
class LocationService : LifecycleService() {

    @Inject
    lateinit var notificationHelper: LocationNotificationHelper

    @Inject
    lateinit var locationRepository: LocationRepository

    private var trackingJob: Job? = null
    private var sessionStartedAtMillis: Long = 0L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            LocationServiceConstants.ACTION_START_TRACKING -> startTracking(startId)

            LocationServiceConstants.ACTION_NOTIFICATION_DISMISSED -> {
                trackingJob?.cancel()
                trackingJob = null
            }

            LocationServiceConstants.ACTION_STOP_TRACKING -> {
                stopTracking()
                stopSelf()
            }

            else -> stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        stopTracking()
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        stopTracking()
        super.onDestroy()
    }

    private fun startTracking(startId: Int) {
        sessionStartedAtMillis = System.currentTimeMillis()

        val notification = notificationHelper.buildTrackingNotification(
            startedAtMillis = sessionStartedAtMillis,
        )
        val foregroundServiceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        } else {
            0
        }

        try {
            ServiceCompat.startForeground(
                this,
                LocationServiceConstants.TRACKING_NOTIFICATION_ID,
                notification,
                foregroundServiceType,
            )
        } catch (_: Exception) {
            stopSelf(startId)
            return
        }

        trackingJob?.cancel()
        trackingJob = locationRepository
            .observeLocation(MapConstants.LOCATION_UPDATE_INTERVAL_MILLIS)
            .onEach { location ->
                notificationHelper.notifyTrackingNotification(
                    location = location,
                    startedAtMillis = sessionStartedAtMillis,
                )
            }
            .catch { /* Keep foreground notification alive if a transient provider error occurs */ }
            .launchIn(lifecycleScope)
    }

    private fun stopTracking() {
        trackingJob?.cancel()
        trackingJob = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }
}
