package com.example.shine.core.data.repository

import com.example.shine.core.location.LocationClient
import com.example.shine.core.location.model.LocationResult
import com.example.shine.core.model.LocationData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationRepositoryImpl @Inject constructor(
    private val locationClient: LocationClient,
) : LocationRepository {

    override fun observeLocationEnabled(): Flow<Boolean> =
        locationClient.observeLocationEnabled()

    override suspend fun getCurrentLocation(): LocationResult =
        locationClient.getCurrentLocation()

    override fun observeLocation(intervalMillis: Long): Flow<LocationData> =
        locationClient.observeLocationUpdates(intervalMillis).map { location ->
            LocationData(
                latitude = location.latitude,
                longitude = location.longitude,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                timestampMillis = location.time,
            )
        }
}
