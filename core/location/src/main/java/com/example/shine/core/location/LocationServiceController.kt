package com.example.shine.core.location

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

interface LocationServiceController {
    fun start()
    fun stop()
}

internal class LocationServiceControllerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : LocationServiceController {

    override fun start() {
        val intent = Intent(context, LocationService::class.java).apply {
            action = LocationConstants.ACTION_START_TRACKING
        }
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }
    }

    override fun stop() {
        context.stopService(Intent(context, LocationService::class.java))
    }
}
