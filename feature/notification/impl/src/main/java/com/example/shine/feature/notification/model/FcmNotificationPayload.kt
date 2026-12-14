package com.example.shine.feature.notification.model

import com.example.shine.core.model.ConversationType
import kotlinx.serialization.Serializable

data class FcmNotificationPayload(
    val title: String,
    val description: String,
    val data: FcmMessageData,
)

@Serializable
data class FcmMessageData(
    val conversationId: String? = null,
    val messageId: String? = null,
    val type: ConversationType = ConversationType.CHANNEL,
    val title: String? = null,
    val description: String? = null,
)
