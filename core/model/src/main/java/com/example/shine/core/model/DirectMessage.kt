package com.example.shine.core.model

data class DirectMessage(
    override val id: String,
    override val name: String,
    override val type: ConversationType = ConversationType.DIRECT,
    override val createdAt: Long? = null,
    override val lastActivityAt: Long? = null,
) : Conversation
