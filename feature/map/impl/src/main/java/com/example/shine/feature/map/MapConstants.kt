package com.example.shine.feature.map

import com.google.android.gms.maps.model.LatLng

object MapConstants {
    const val DEFAULT_LATITUDE = 10.7769
    const val DEFAULT_LONGITUDE = 106.7009
    val DEFAULT_LAT_LNG = LatLng(DEFAULT_LATITUDE, DEFAULT_LONGITUDE)

    const val DEFAULT_CITY_ZOOM = 12f
    const val USER_LOCATION_ZOOM = 16f
    const val LOCATION_UPDATE_INTERVAL_MILLIS = 5_000L
}
