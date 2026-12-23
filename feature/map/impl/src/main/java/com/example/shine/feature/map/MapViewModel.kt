package com.example.shine.feature.map

import androidx.lifecycle.viewModelScope
import com.example.shine.core.analytics.AnalyticsConstants
import com.example.shine.core.analytics.AnalyticsTracker
import com.example.shine.core.common.base.BaseViewModel
import com.example.shine.core.common.permission.PermissionStatus
import com.example.shine.core.data.repository.LocationRepository
import com.example.shine.core.model.LocationData
import com.example.shine.feature.map.service.LocationServiceController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MapViewModel @Inject constructor(
    private val locationRepository: LocationRepository,
    private val locationServiceController: LocationServiceController,
    analyticsTracker: AnalyticsTracker,
) : BaseViewModel() {

    private val permissionStatus = MutableStateFlow<PermissionStatus>(PermissionStatus.Idle)

    private val locationEnabled: StateFlow<Boolean?> = locationRepository.observeLocationEnabled()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    val uiState: StateFlow<MapUiState> = combine(
        permissionStatus,
        locationEnabled,
    ) { status, enabled ->
        status to enabled
    }
        .distinctUntilChanged()
        .flatMapLatest { (status, enabled) ->
            when (status) {
                PermissionStatus.Idle -> flowOf(MapUiState.Loading)

                PermissionStatus.Denied,
                PermissionStatus.PermanentDenied,
                -> flowOf(MapUiState.PermissionDenied)

                PermissionStatus.Granted -> when (enabled) {
                    null -> flowOf(MapUiState.Loading)

                    false -> flowOf(MapUiState.LocationDisabled)

                    true ->
                        locationRepository
                            .observeLocation(MapConstants.LOCATION_UPDATE_INTERVAL_MILLIS)
                            .map<LocationData, MapUiState> { MapUiState.Tracking(userLocation = it) }
                            .onStart { emit(MapUiState.Tracking()) }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MapUiState.Loading,
        )

    init {
        analyticsTracker.logEvent(AnalyticsConstants.EVENT_MAP_OPENED)

        combine(permissionStatus, locationEnabled) { status, enabled ->
            status == PermissionStatus.Granted && enabled == true
        }
            .distinctUntilChanged()
            .dropWhile { !it }
            .onEach { shouldRun ->
                if (shouldRun) {
                    locationServiceController.start()
                } else {
                    locationServiceController.stop()
                }
            }
            .onCompletion { locationServiceController.stop() }
            .launchIn(viewModelScope)
    }

    fun onPermissionStatusChanged(status: PermissionStatus) {
        permissionStatus.value = status
    }
}
