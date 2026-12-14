package com.example.shine.feature.map.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.shine.feature.map.utils.LocationServiceConstants
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

interface LocationServiceController {
    fun start()
    fun stop()
}

internal class DefaultLocationServiceController @Inject constructor(
    @ApplicationContext private val context: Context,
) : LocationServiceController {

    override fun start() {
        val intent = Intent(context, LocationService::class.java).apply {
            action = LocationServiceConstants.ACTION_START_TRACKING
        }
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }
    }

    override fun stop() {
        context.stopService(Intent(context, LocationService::class.java))
    }
}
