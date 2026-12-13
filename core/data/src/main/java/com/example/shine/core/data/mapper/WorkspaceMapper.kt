package com.example.shine.core.data.mapper

import com.example.shine.core.database.entity.WorkspaceEntity
import com.example.shine.core.network.dto.WorkspaceDto

internal fun WorkspaceDto.toEntity(): WorkspaceEntity = WorkspaceEntity(
    id = id,
    name = name,
    isActive = isActive ?: true,
    subdomain = subdomain,
    logoUrl = logo?.signedUrl,
)
