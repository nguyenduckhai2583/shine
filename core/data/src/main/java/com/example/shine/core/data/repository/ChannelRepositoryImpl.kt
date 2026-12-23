package com.example.shine.core.data.repository

import com.example.shine.core.common.util.suspendRunCatching
import com.example.shine.core.data.mapper.toEntity
import com.example.shine.core.data.sync.ChannelSyncScheduler
import com.example.shine.core.database.dao.ChannelDao
import com.example.shine.core.database.entity.ChannelEntity
import com.example.shine.core.database.entity.toDomain
import com.example.shine.core.database.entity.toEntity
import com.example.shine.core.datastore.UserPreferencesDataSource
import com.example.shine.core.model.Channel
import com.example.shine.core.model.SyncStatus
import com.example.shine.core.network.ChatApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChannelRepositoryImpl @Inject constructor(
    private val api: ChatApi,
    private val channelDao: ChannelDao,
    private val channelSyncScheduler: ChannelSyncScheduler,
    private val userPreferencesDataSource: UserPreferencesDataSource,
) : ChannelRepository {

    override suspend fun getChannels(workspaceId: String): Result<Unit> = suspendRunCatching {
        val serverEntities = api.getChannels(workspaceId).map { dto ->
            dto.toEntity(workspaceId = workspaceId)
        }
        channelDao.replaceSyncedChannels(workspaceId, serverEntities)
    }

    override suspend fun getRecentChannels(workspaceId: String, limit: Int): List<Channel> =
        channelDao.getRecentChannels(workspaceId, limit).map { it.toDomain() }

    override suspend fun getChannel(id: String, workspaceId: String): Result<Unit> = suspendRunCatching {
        val entity = api.getConversation(id).toEntity(workspaceId = workspaceId)
        channelDao.upsertChannel(entity)
    }

    override suspend fun createChannel(name: String, workspaceId: String): Result<Unit> = suspendRunCatching {
        channelDao.upsertChannel(
            ChannelEntity(
                name = name,
                workspaceId = workspaceId,
                syncStatus = SyncStatus.PENDING,
            )
        )
        channelSyncScheduler.scheduleImmediateSync()
    }

    override suspend fun deleteChannel(channelId: String): Result<Unit> = suspendRunCatching {
        channelDao.deleteChannel(channelId)
    }

    override fun getChannelsFlow(workspaceId: String, limit: Int): Flow<List<Channel>> =
        channelDao.observeChannels(workspaceId, limit).map { entities ->
            entities.map { it.toDomain() }
        }

    override fun getChannelFlow(id: String): Flow<Channel?> =
        channelDao.observeChannel(id).map { it?.toDomain() }

    override fun recentChannelIdsFlow(workspaceId: String): Flow<List<String>> =
        userPreferencesDataSource.recentChannelIds(workspaceId)

    override suspend fun recordRecentChannel(workspaceId: String, channelId: String) {
        userPreferencesDataSource.recordRecentChannel(workspaceId, channelId)
    }

    override suspend fun onChannelCreated(channel: Channel, workspaceId: String) {
        channelDao.upsertChannel(channel.toEntity(workspaceId = workspaceId))
    }

    override suspend fun clear() {
        channelDao.clearAll()
        userPreferencesDataSource.clearRecentChannels()
        channelSyncScheduler.cancelSync()
    }
}
