package com.example.shine.feature.profile.api

import com.example.shine.core.navigation.AuthenticatedNavKey
import kotlinx.serialization.Serializable

@Serializable
data object ProfileNavKey : AuthenticatedNavKey

const val PROFILE_AVATAR_RESULT_KEY = "profile_avatar"
