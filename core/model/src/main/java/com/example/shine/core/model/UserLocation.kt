package com.example.shine.core.model

data class UserLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null,
    val timestampMillis: Long = 0L,
    val isApproximate: Boolean = false,
)
