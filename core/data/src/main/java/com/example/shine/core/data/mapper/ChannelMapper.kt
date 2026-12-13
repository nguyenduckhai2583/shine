package com.example.shine.core.data.mapper

import com.example.shine.core.database.entity.ChannelEntity
import com.example.shine.core.model.SyncStatus
import com.example.shine.core.network.dto.ChannelDto

internal fun ChannelDto.toEntity(workspaceId: String): ChannelEntity = ChannelEntity(
    localId = id,
    id = id,
    workspaceId = workspaceId,
    name = name.orEmpty(),
    isPrivate = isPrivate == true,
    isEncrypted = isEncrypted == true,
    isDefault = isDefault == true,
    categoryName = category?.name,
    createdAt = createdAt ?: System.currentTimeMillis(),
    lastActivityAt = lastActivityAt ?: System.currentTimeMillis(),
    syncStatus = SyncStatus.SYNCED,
)
