package com.example.shine.feature.map

import com.example.shine.core.model.LocationData

sealed interface MapUiState {
    data object Loading : MapUiState
    data object PermissionDenied : MapUiState
    data object LocationDisabled : MapUiState
    data class Tracking(val userLocation: LocationData? = null) : MapUiState
}
