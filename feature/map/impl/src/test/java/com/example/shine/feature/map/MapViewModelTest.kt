package com.example.shine.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.example.shine.core.common.permission.PermissionStatus
import com.example.shine.core.model.UserLocation
import com.example.shine.core.testing.repository.FakeLocationRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.core.testing.util.FakeLocationServiceController
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val locationRepository = FakeLocationRepository()
    private val locationServiceController = FakeLocationServiceController()

    private fun createViewModel() = MapViewModel(
        locationRepository = locationRepository,
        locationServiceController = locationServiceController,
    )

    @Test
    fun initialStateBeforePermissionGranted_isLoading_andServiceNotStarted() {
        val viewModel = createViewModel()

        assertEquals(MapUiState.Loading, viewModel.uiState.value)
        assertEquals(0, locationServiceController.startCalls)
        assertEquals(0, locationServiceController.stopCalls)
        assertFalse(locationServiceController.isRunning)
    }

    @Test
    fun permissionDeniedAndPermanentDenied_emitPermissionDeniedWithoutStartingCollectorOrService() = runTest {
        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(MapUiState.Loading, awaitItem())

            viewModel.onPermissionStatusChanged(PermissionStatus.Denied)
            assertEquals(MapUiState.PermissionDenied, awaitItem())

            viewModel.onPermissionStatusChanged(PermissionStatus.Idle)
            assertEquals(MapUiState.Loading, awaitItem())

            viewModel.onPermissionStatusChanged(PermissionStatus.PermanentDenied)
            assertEquals(MapUiState.PermissionDenied, awaitItem())

            assertEquals(0, locationRepository.activeCollectorsCount)
            assertEquals(0, locationServiceController.startCalls)
            assertEquals(0, locationServiceController.stopCalls)
            assertFalse(locationServiceController.isRunning)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun permissionGrantedAndLocationEnabled_startsServiceAndObservesUpdates() = runTest {
        val viewModel = createViewModel()
        val firstFix = UserLocation(latitude = 10.7769, longitude = 106.7009, accuracyMeters = 15f)
        val secondFix = UserLocation(latitude = 10.7775, longitude = 106.7015, accuracyMeters = 8f)
        viewModel.onPermissionStatusChanged(PermissionStatus.Granted)

        viewModel.uiState.test {
            val initialState = expectMostRecentItem() as MapUiState.Tracking
            assertNull(initialState.userLocation)
            assertEquals(1, locationRepository.activeCollectorsCount)
            assertEquals(MapConstants.LOCATION_UPDATE_INTERVAL_MILLIS, locationRepository.lastObservedIntervalMillis)
            assertEquals(1, locationServiceController.startCalls)
            assertTrue(locationServiceController.isRunning)

            locationRepository.emitLocation(firstFix)
            assertEquals(MapUiState.Tracking(firstFix), awaitItem())

            locationRepository.emitLocation(secondFix)
            assertEquals(MapUiState.Tracking(secondFix), awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun locationDisabled_emitsLocationDisabledWithoutStartingCollectorOrService() = runTest {
        locationRepository.locationEnabled = false
        val viewModel = createViewModel()
        viewModel.onPermissionStatusChanged(PermissionStatus.Granted)

        viewModel.uiState.test {
            assertEquals(MapUiState.LocationDisabled, expectMostRecentItem())
            assertEquals(0, locationRepository.activeCollectorsCount)
            assertEquals(0, locationServiceController.startCalls)
            assertFalse(locationServiceController.isRunning)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun observeLocationEnabled_togglesCollectorAndServiceReactively() = runTest {
        locationRepository.locationEnabled = false
        val viewModel = createViewModel()
        val fix = UserLocation(latitude = 21.0285, longitude = 105.8542, accuracyMeters = 10f)
        viewModel.onPermissionStatusChanged(PermissionStatus.Granted)

        viewModel.uiState.test {
            assertEquals(MapUiState.LocationDisabled, expectMostRecentItem())
            assertEquals(0, locationRepository.activeCollectorsCount)
            assertFalse(locationServiceController.isRunning)

            locationRepository.locationEnabled = true

            assertEquals(MapUiState.Tracking(), awaitItem())
            assertEquals(1, locationRepository.activeCollectorsCount)
            assertEquals(1, locationServiceController.startCalls)
            assertTrue(locationServiceController.isRunning)

            locationRepository.emitLocation(fix)
            assertEquals(MapUiState.Tracking(fix), awaitItem())

            locationRepository.locationEnabled = false
            assertEquals(MapUiState.LocationDisabled, awaitItem())
            assertEquals(0, locationRepository.activeCollectorsCount)
            assertEquals(1, locationServiceController.stopCalls)
            assertFalse(locationServiceController.isRunning)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun permissionRevoked_withoutActiveUiCollector_stillStopsRunningService() = runTest {
        val viewModel = createViewModel()
        viewModel.onPermissionStatusChanged(PermissionStatus.Granted)
        assertTrue(locationServiceController.isRunning)
        assertEquals(1, locationServiceController.startCalls)

        viewModel.onPermissionStatusChanged(PermissionStatus.Denied)

        assertFalse(locationServiceController.isRunning)
        assertEquals(1, locationServiceController.stopCalls)
    }

    @Test
    fun cancellingUiStateCollection_stopsLocationCollectorAfterTimeout_whileServiceKeepsRunning() = runTest {
        val viewModel = createViewModel()
        viewModel.onPermissionStatusChanged(PermissionStatus.Granted)

        viewModel.uiState.test {
            expectMostRecentItem()
            assertEquals(1, locationRepository.activeCollectorsCount)
            assertTrue(locationServiceController.isRunning)
            cancelAndIgnoreRemainingEvents()
        }

        testScheduler.advanceTimeBy(5_001L)
        testScheduler.runCurrent()

        assertEquals(0, locationRepository.activeCollectorsCount)
        assertTrue(locationServiceController.isRunning)
    }

    @Test
    fun clearingViewModel_stopsRunningService() = runTest {
        val store = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = createViewModel() as T
        }
        val viewModel = ViewModelProvider(store, factory)[MapViewModel::class.java]
        viewModel.onPermissionStatusChanged(PermissionStatus.Granted)
        assertTrue(locationServiceController.isRunning)

        store.clear()

        assertFalse(locationServiceController.isRunning)
        assertEquals(1, locationServiceController.stopCalls)
    }
}
