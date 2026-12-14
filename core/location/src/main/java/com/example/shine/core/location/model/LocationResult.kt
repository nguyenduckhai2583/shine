package com.example.shine.core.location.model

import android.location.Location

sealed interface LocationResult {
    data class Success(val location: Location) : LocationResult
    data object PermissionDenied : LocationResult
    data object LocationDisabled : LocationResult
    data object Unavailable : LocationResult
}
