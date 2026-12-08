package com.example.shine.core.data.testdoubles

import com.example.shine.core.database.dao.ChannelDao
import com.example.shine.core.database.entity.ChannelEntity
import com.example.shine.core.model.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeChannelDao : ChannelDao {

    private val entitiesFlow = MutableStateFlow<List<ChannelEntity>>(emptyList())

    override fun observeChannels(workspaceId: String, limit: Int): Flow<List<ChannelEntity>> =
        entitiesFlow.map { list -> filterAndSortByCreatedAt(list, workspaceId, limit) }

    override fun observeChannel(idOrLocalId: String): Flow<ChannelEntity?> =
        entitiesFlow.map { list -> list.firstOrNull { it.id == idOrLocalId || it.localId == idOrLocalId } }

    override suspend fun getChannels(workspaceId: String, limit: Int): List<ChannelEntity> =
        filterAndSortByCreatedAt(entitiesFlow.value, workspaceId, limit)

    override suspend fun getRecentChannels(
        workspaceId: String,
        limit: Int,
        excludedStatus: SyncStatus,
    ): List<ChannelEntity> {
        val sorted = entitiesFlow.value
            .filter { it.workspaceId == workspaceId && it.syncStatus != excludedStatus }
            .sortedByDescending { it.lastActivityAt ?: it.createdAt ?: 0L }
        return if (limit > 0) sorted.take(limit) else sorted
    }

    override suspend fun getChannel(idOrLocalId: String): ChannelEntity? =
        entitiesFlow.value.firstOrNull { it.id == idOrLocalId || it.localId == idOrLocalId }

    override suspend fun getChannelsBySyncStatus(status: SyncStatus): List<ChannelEntity> =
        entitiesFlow.value.filter { it.syncStatus == status }

    override suspend fun upsertChannel(channel: ChannelEntity) {
        entitiesFlow.update { current ->
            current.filterNot { it.localId == channel.localId } + channel
        }
    }

    override suspend fun upsertChannels(channels: List<ChannelEntity>) {
        val incomingIds = channels.map { it.localId }.toSet()
        entitiesFlow.update { current ->
            current.filterNot { it.localId in incomingIds } + channels
        }
    }

    override suspend fun markSynced(localId: String, serverId: String, status: SyncStatus) {
        entitiesFlow.update { current ->
            current.map { entity ->
                if (entity.localId == localId) {
                    entity.copy(id = serverId, syncStatus = status, syncErrorMessage = null)
                } else {
                    entity
                }
            }
        }
    }

    override suspend fun markSyncError(localId: String, errorMessage: String?, status: SyncStatus) {
        entitiesFlow.update { current ->
            current.map { entity ->
                if (entity.localId == localId) {
                    entity.copy(syncStatus = status, syncErrorMessage = errorMessage)
                } else {
                    entity
                }
            }
        }
    }

    override suspend fun deleteChannel(idOrLocalId: String) {
        entitiesFlow.update { current ->
            current.filterNot { it.id == idOrLocalId || it.localId == idOrLocalId }
        }
    }

    override suspend fun clearSyncedChannels(workspaceId: String, status: SyncStatus) {
        entitiesFlow.update { current ->
            current.filterNot { it.workspaceId == workspaceId && it.syncStatus == status }
        }
    }

    override suspend fun clearAll() {
        entitiesFlow.value = emptyList()
    }

    private fun filterAndSortByCreatedAt(
        list: List<ChannelEntity>,
        workspaceId: String,
        limit: Int,
    ): List<ChannelEntity> {
        val sorted = list
            .filter { it.workspaceId == workspaceId }
            .sortedWith(
                compareByDescending<ChannelEntity> { it.createdAt }
                    .thenByDescending { it.lastActivityAt },
            )
        return if (limit > 0) sorted.take(limit) else sorted
    }
}
