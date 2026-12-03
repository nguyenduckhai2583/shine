package com.example.shine.core.data.repository

import app.cash.turbine.test
import com.example.shine.core.location.LocationClient
import com.example.shine.core.location.LocationResult
import com.example.shine.core.model.UserLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationRepositoryImplTest {

    private class FakeLocationClient : LocationClient {
        val enabledFlow = MutableStateFlow(true)
        var currentLocationResult: LocationResult = LocationResult.Unavailable
        var lastObservedIntervalMillis: Long? = null
        val updates = MutableSharedFlow<UserLocation>(replay = 1)

        override fun observeLocationEnabled(): Flow<Boolean> = enabledFlow.asStateFlow()

        override suspend fun getCurrentLocation(): LocationResult = currentLocationResult

        override fun observeLocationUpdates(intervalMillis: Long): Flow<UserLocation> {
            lastObservedIntervalMillis = intervalMillis
            return updates
        }
    }

    private fun createRepository(client: FakeLocationClient = FakeLocationClient()): LocationRepositoryImpl =
        LocationRepositoryImpl(locationClient = client)

    @Test
    fun observeLocationEnabled_delegatesToLocationClient() = runTest {
        val client = FakeLocationClient()
        client.enabledFlow.value = false
        val repository = createRepository(client)

        repository.observeLocationEnabled().test {
            assertFalse(awaitItem())
            client.enabledFlow.value = true
            assertTrue(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun getCurrentLocation_returnsLocationClientResult() = runTest {
        val expected = LocationResult.Success(
            UserLocation(latitude = 10.7769, longitude = 106.7009, accuracyMeters = 10f),
        )
        val client = FakeLocationClient()
        val repository = createRepository(client)

        client.currentLocationResult = expected
        assertEquals(expected, repository.getCurrentLocation())

        client.currentLocationResult = LocationResult.PermissionDenied
        assertEquals(LocationResult.PermissionDenied, repository.getCurrentLocation())

        client.currentLocationResult = LocationResult.LocationDisabled
        assertEquals(LocationResult.LocationDisabled, repository.getCurrentLocation())

        client.currentLocationResult = LocationResult.Unavailable
        assertEquals(LocationResult.Unavailable, repository.getCurrentLocation())
    }

    @Test
    fun observeLocation_forwardsIntervalAndStreamsUserLocations() = runTest {
        val client = FakeLocationClient()
        val repository = createRepository(client)
        val first = UserLocation(latitude = 10.1, longitude = 106.1)
        val second = UserLocation(latitude = 10.2, longitude = 106.2)

        repository.observeLocation(intervalMillis = 2_500L).test {
            assertEquals(2_500L, client.lastObservedIntervalMillis)
            client.updates.emit(first)
            assertEquals(first, awaitItem())
            client.updates.emit(second)
            assertEquals(second, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
