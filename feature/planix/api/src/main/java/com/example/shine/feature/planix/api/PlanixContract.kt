package com.example.shine.feature.planix.api

import com.example.shine.core.navigation.AuthenticatedNavKey
import kotlinx.serialization.Serializable

@Serializable
data object PlanixListNavKey : AuthenticatedNavKey

@Serializable
data class PlanixDetailNavKey(val projectId: String) : AuthenticatedNavKey
