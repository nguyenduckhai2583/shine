package com.example.shine.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.example.shine.core.analytics.AnalyticsConstants
import com.example.shine.core.common.permission.PermissionStatus
import com.example.shine.core.model.LocationData
import com.example.shine.core.testing.repository.FakeLocationRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.core.testing.util.FakeAnalyticsTracker
import com.example.shine.feature.map.service.FakeLocationServiceController
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
    private val analyticsTracker = FakeAnalyticsTracker()

    private fun createViewModel() = MapViewModel(
        locationRepository = locationRepository,
        locationServiceController = locationServiceController,
        analyticsTracker = analyticsTracker,
    )

    @Test
    fun init_logsMapOpenedEvent() {
        createViewModel()

        assertEquals(
            listOf(AnalyticsConstants.EVENT_MAP_OPENED to emptyMap<String, String>()),
            analyticsTracker.loggedEvents,
        )
    }

    @Test
    fun permissionNotGranted_onInit_keepsLoadingAndServiceStopped() {
        val viewModel = createViewModel()

        assertEquals(MapUiState.Loading, viewModel.uiState.value)
        assertEquals(0, locationServiceController.startCalls)
        assertEquals(0, locationServiceController.stopCalls)
        assertFalse(locationServiceController.isRunning)
    }

    @Test
    fun permissionDeniedOrPermanentDenied_emitsPermissionDeniedWithoutStartingCollectorOrService() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(MapUiState.Loading, viewModel.uiState.value)

        viewModel.onPermissionStatusChanged(PermissionStatus.Denied)
        assertEquals(MapUiState.PermissionDenied, viewModel.uiState.value)

        viewModel.onPermissionStatusChanged(PermissionStatus.Idle)
        assertEquals(MapUiState.Loading, viewModel.uiState.value)

        viewModel.onPermissionStatusChanged(PermissionStatus.PermanentDenied)
        assertEquals(MapUiState.PermissionDenied, viewModel.uiState.value)

        assertEquals(0, locationRepository.activeCollectorsCount)
        assertEquals(0, locationServiceController.startCalls)
        assertEquals(0, locationServiceController.stopCalls)
        assertFalse(locationServiceController.isRunning)
    }

    @Test
    fun permissionGrantedWithLocationEnabled_startsServiceAndStreamsLocationUpdates() = runTest {
        val viewModel = createViewModel()
        val firstFix = LocationData(latitude = 10.7769, longitude = 106.7009, accuracyMeters = 15f)
        val secondFix = LocationData(latitude = 10.7775, longitude = 106.7015, accuracyMeters = 8f)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.onPermissionStatusChanged(PermissionStatus.Granted)

        val initialState = viewModel.uiState.value as MapUiState.Tracking
        assertNull(initialState.userLocation)
        assertEquals(1, locationRepository.activeCollectorsCount)
        assertEquals(MapConstants.LOCATION_UPDATE_INTERVAL_MILLIS, locationRepository.lastObservedIntervalMillis)
        assertEquals(1, locationServiceController.startCalls)
        assertTrue(locationServiceController.isRunning)

        locationRepository.emitLocation(firstFix)
        assertEquals(MapUiState.Tracking(firstFix), viewModel.uiState.value)

        locationRepository.emitLocation(secondFix)
        assertEquals(MapUiState.Tracking(secondFix), viewModel.uiState.value)
    }

    @Test
    fun locationDisabled_whenPermissionGranted_emitsLocationDisabledWithoutStartingCollectorOrService() = runTest {
        locationRepository.locationEnabled = false
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.onPermissionStatusChanged(PermissionStatus.Granted)

        assertEquals(MapUiState.LocationDisabled, viewModel.uiState.value)
        assertEquals(0, locationRepository.activeCollectorsCount)
        assertEquals(0, locationServiceController.startCalls)
        assertFalse(locationServiceController.isRunning)
    }

    @Test
    fun locationEnabledState_whenToggled_startsAndStopsCollectorAndServiceReactively() = runTest {
        locationRepository.locationEnabled = false
        val viewModel = createViewModel()
        val fix = LocationData(latitude = 21.0285, longitude = 105.8542, accuracyMeters = 10f)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.onPermissionStatusChanged(PermissionStatus.Granted)
        assertEquals(MapUiState.LocationDisabled, viewModel.uiState.value)
        assertEquals(0, locationRepository.activeCollectorsCount)
        assertFalse(locationServiceController.isRunning)

        locationRepository.locationEnabled = true
        assertEquals(MapUiState.Tracking(), viewModel.uiState.value)
        assertEquals(1, locationRepository.activeCollectorsCount)
        assertEquals(1, locationServiceController.startCalls)
        assertTrue(locationServiceController.isRunning)

        locationRepository.emitLocation(fix)
        assertEquals(MapUiState.Tracking(fix), viewModel.uiState.value)

        locationRepository.locationEnabled = false
        assertEquals(MapUiState.LocationDisabled, viewModel.uiState.value)
        assertEquals(0, locationRepository.activeCollectorsCount)
        assertEquals(1, locationServiceController.stopCalls)
        assertFalse(locationServiceController.isRunning)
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
    fun uiStateCollection_whenCancelled_stopsLocationCollectorAfterTimeoutWhileKeepingServiceRunning() = runTest {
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
    fun viewModel_whenCleared_stopsRunningService() = runTest {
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
