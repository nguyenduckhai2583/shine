package com.example.shine.core.model

data class AppRemoteConfig(
    val minVersionCode: Long = DEFAULT_MIN_VERSION_CODE,
    val isMapFeatureEnabled: Boolean = DEFAULT_MAP_FEATURE_ENABLED,
) {
    companion object {
        const val DEFAULT_MIN_VERSION_CODE = 1L
        const val DEFAULT_MAP_FEATURE_ENABLED = true
    }
}
