package com.example.shine.core.location

import com.example.shine.core.model.UserLocation

sealed interface LocationResult {
    data class Success(val location: UserLocation) : LocationResult
    data object PermissionDenied : LocationResult
    data object LocationDisabled : LocationResult
    data object Unavailable : LocationResult
}
