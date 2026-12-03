package com.example.shine.core.location

import com.example.shine.core.model.UserLocation
import kotlinx.coroutines.flow.Flow

interface LocationClient {
    fun observeLocationEnabled(): Flow<Boolean>

    suspend fun getCurrentLocation(): LocationResult

    fun observeLocationUpdates(intervalMillis: Long): Flow<UserLocation>
}
