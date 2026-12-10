package com.example.shine.core.fcm

import com.example.shine.core.model.ConversationType
import kotlinx.serialization.Serializable

@Serializable
data class FcmMessageDataDto(
    val conversationId: String? = null,
    val messageId: String? = null,
    val type: ConversationType = ConversationType.CHANNEL,
    val title: String? = null,
    val description: String? = null,
)
