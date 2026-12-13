package com.example.shine.core.data.mapper

import com.example.shine.core.database.entity.UserEntity
import com.example.shine.core.network.dto.UserProfileDto

internal fun UserProfileDto.toEntity(fallbackAvatarUrl: String? = null): UserEntity = UserEntity(
    id = id,
    email = email,
    firstName = firstName,
    lastName = lastName,
    avatarUrl = avatar?.signedUrl?.takeIf { it.isNotBlank() } ?: fallbackAvatarUrl,
)
