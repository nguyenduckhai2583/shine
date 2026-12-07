package com.example.shine.feature.share.api

import com.example.shine.core.navigation.AuthenticatedNavKey
import kotlinx.serialization.Serializable

@Serializable
data class ShareNavKey(
    val imageUris: List<String>,
) : AuthenticatedNavKey
