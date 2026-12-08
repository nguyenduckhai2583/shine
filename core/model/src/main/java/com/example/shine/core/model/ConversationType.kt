package com.example.shine.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ConversationType {
    CHANNEL,
    THREAD,
    DIRECT,
    GROUP,
}
