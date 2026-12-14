package com.example.shine.core.data.repository

import android.location.Location
import app.cash.turbine.test
import com.example.shine.core.location.LocationClient
import com.example.shine.core.location.model.LocationResult
import com.example.shine.core.model.LocationData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class LocationRepositoryImplTest {

    private class FakeLocationClient : LocationClient {
        val enabledFlow = MutableStateFlow(true)
        var currentLocationResult: LocationResult = LocationResult.Unavailable
        var lastObservedIntervalMillis: Long? = null
        val updates = MutableSharedFlow<Location>(replay = 1)

        override fun observeLocationEnabled(): Flow<Boolean> = enabledFlow.asStateFlow()

        override suspend fun getCurrentLocation(): LocationResult = currentLocationResult

        override fun observeLocationUpdates(intervalMillis: Long): Flow<Location> {
            lastObservedIntervalMillis = intervalMillis
            return updates
        }
    }

    private fun createRepository(client: FakeLocationClient = FakeLocationClient()): LocationRepositoryImpl =
        LocationRepositoryImpl(locationClient = client)

    private fun mockLocation(
        latitude: Double,
        longitude: Double,
        accuracy: Float? = null,
        time: Long = 0L,
    ): Location = mock(Location::class.java).apply {
        `when`(this.latitude).thenReturn(latitude)
        `when`(this.longitude).thenReturn(longitude)
        `when`(hasAccuracy()).thenReturn(accuracy != null)
        if (accuracy != null) {
            `when`(this.accuracy).thenReturn(accuracy)
        }
        `when`(this.time).thenReturn(time)
    }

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
            mockLocation(latitude = 10.7769, longitude = 106.7009, accuracy = 10f),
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
    fun observeLocation_forwardsIntervalAndMapsToLocationData() = runTest {
        val client = FakeLocationClient()
        val repository = createRepository(client)
        val first = mockLocation(latitude = 10.1, longitude = 106.1, accuracy = 12.5f, time = 1_000L)
        val second = mockLocation(latitude = 10.2, longitude = 106.2, accuracy = null, time = 2_000L)

        repository.observeLocation(intervalMillis = 2_500L).test {
            assertEquals(2_500L, client.lastObservedIntervalMillis)
            client.updates.emit(first)
            assertEquals(
                LocationData(latitude = 10.1, longitude = 106.1, accuracyMeters = 12.5f, timestampMillis = 1_000L),
                awaitItem(),
            )
            client.updates.emit(second)
            assertEquals(
                LocationData(latitude = 10.2, longitude = 106.2, accuracyMeters = null, timestampMillis = 2_000L),
                awaitItem(),
            )
            cancelAndIgnoreRemainingEvents()
        }
    }
}
