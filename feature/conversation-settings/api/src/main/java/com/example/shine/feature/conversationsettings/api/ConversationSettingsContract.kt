package com.example.shine.feature.conversationsettings.api

import com.example.shine.core.navigation.AuthenticatedNavKey
import com.example.shine.feature.conversationsettings.ConversationType
import kotlinx.serialization.Serializable

@Serializable
data class ConversationSettingsNavKey(
    val conversationId: String,
    val type: ConversationType,
) : AuthenticatedNavKey
