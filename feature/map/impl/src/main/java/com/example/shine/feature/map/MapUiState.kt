package com.example.shine.feature.map

import com.example.shine.core.model.UserLocation

sealed interface MapUiState {
    data object Loading : MapUiState
    data object PermissionDenied : MapUiState
    data object LocationDisabled : MapUiState
    data class Tracking(val userLocation: UserLocation? = null) : MapUiState
}
