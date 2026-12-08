package com.example.shine.core.model

sealed interface Conversation {
    val id: String
    val name: String
    val type: ConversationType
    val createdAt: Long?
    val lastActivityAt: Long?

    val lastUpdatedAt: Long
        get() = lastActivityAt ?: createdAt ?: 0L
}
