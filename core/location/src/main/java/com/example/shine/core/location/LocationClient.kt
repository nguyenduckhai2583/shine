package com.example.shine.core.location

import android.location.Location
import com.example.shine.core.location.model.LocationResult
import kotlinx.coroutines.flow.Flow

interface LocationClient {
    fun observeLocationEnabled(): Flow<Boolean>

    suspend fun getCurrentLocation(): LocationResult

    fun observeLocationUpdates(intervalMillis: Long): Flow<Location>
}
