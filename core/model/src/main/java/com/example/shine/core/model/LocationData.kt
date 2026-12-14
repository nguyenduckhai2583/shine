package com.example.shine.core.model

data class LocationData(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null,
    val timestampMillis: Long = 0L,
)
