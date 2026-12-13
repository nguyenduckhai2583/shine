package com.example.shine.core.data.mapper

import com.example.shine.core.database.entity.ProjectEntity
import com.example.shine.core.network.dto.ProjectDto
import com.example.shine.core.network.dto.resolveLogoUrl

internal fun ProjectDto.toEntity(): ProjectEntity = ProjectEntity(
    id = id,
    name = name.orEmpty(),
    prefix = prefix,
    status = status,
    logoUrl = resolveLogoUrl(),
    leaderName = null,
)
