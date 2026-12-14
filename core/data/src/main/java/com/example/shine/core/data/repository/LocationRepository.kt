package com.example.shine.core.data.repository

import com.example.shine.core.location.model.LocationResult
import com.example.shine.core.model.LocationData
import kotlinx.coroutines.flow.Flow

interface LocationRepository {
    fun observeLocationEnabled(): Flow<Boolean>

    suspend fun getCurrentLocation(): LocationResult

    fun observeLocation(intervalMillis: Long): Flow<LocationData>
}
