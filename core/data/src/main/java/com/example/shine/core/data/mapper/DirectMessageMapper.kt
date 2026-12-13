package com.example.shine.core.data.mapper

import com.example.shine.core.database.entity.DirectMessageEntity
import com.example.shine.core.network.dto.DirectMessageDto
import com.example.shine.core.network.dto.resolveDisplayName

internal fun DirectMessageDto.toEntity(
    currentUserId: String? = null,
    chatUsersMap: Map<String, String> = emptyMap(),
): DirectMessageEntity = DirectMessageEntity(
    id = id,
    name = resolveDisplayName(currentUserId, chatUsersMap),
    type = type,
    createdAt = createdAt,
    lastActivityAt = lastActivityAt,
)
