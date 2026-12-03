package com.example.shine.core.data.repository

import com.example.shine.core.location.LocationClient
import com.example.shine.core.location.LocationResult
import com.example.shine.core.model.UserLocation
import kotlinx.coroutines.flow.Flow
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

    override fun observeLocation(intervalMillis: Long): Flow<UserLocation> =
        locationClient.observeLocationUpdates(intervalMillis)
}
