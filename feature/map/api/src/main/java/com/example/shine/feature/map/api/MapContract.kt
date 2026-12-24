package com.example.shine.feature.map.api

import com.example.shine.core.navigation.AuthenticatedNavKey
import kotlinx.serialization.Serializable

@Serializable
data object MapNavKey : AuthenticatedNavKey

object MapDeepLinks {
    const val ACTION_SHOW_MAP = "com.example.shine.map.ACTION_SHOW_MAP"
}
