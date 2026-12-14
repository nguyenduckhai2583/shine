package com.example.shine.core.testing.repository

import com.example.shine.core.data.repository.LocationRepository
import com.example.shine.core.location.model.LocationResult
import com.example.shine.core.model.LocationData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class FakeLocationRepository : LocationRepository {

    private val locationEnabledFlow = MutableStateFlow(true)

    var locationEnabled: Boolean
        get() = locationEnabledFlow.value
        set(value) {
            locationEnabledFlow.value = value
        }

    var currentLocationResult: LocationResult = LocationResult.Unavailable
    var lastObservedIntervalMillis: Long? = null
        private set
    var activeCollectorsCount: Int = 0
        private set

    private val locationUpdates = MutableSharedFlow<LocationData>(replay = 1)

    fun emitLocation(location: LocationData) {
        locationUpdates.tryEmit(location)
    }

    override fun observeLocationEnabled(): Flow<Boolean> = locationEnabledFlow.asStateFlow()

    override suspend fun getCurrentLocation(): LocationResult = currentLocationResult

    override fun observeLocation(intervalMillis: Long): Flow<LocationData> = flow {
        lastObservedIntervalMillis = intervalMillis
        activeCollectorsCount++
        try {
            emitAll(locationUpdates)
        } finally {
            activeCollectorsCount--
        }
    }
}
