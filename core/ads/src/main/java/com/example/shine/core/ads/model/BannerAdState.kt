package com.example.shine.core.ads.model

import androidx.compose.runtime.Immutable

@Immutable
data class BannerAdState(
    val enabled: Boolean = false,
    val unitId: String = "",
)
