package com.example.shine.core.ads.model

data class AdMobConfig(
    val isDebug: Boolean,
    val bannerUnitId: String,
    val rewardedUnitId: String,
    val testDeviceIds: List<String> = emptyList(),
)
