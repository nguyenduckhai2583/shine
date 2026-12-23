package com.example.shine.core.testing.repository

import com.example.shine.core.data.repository.ChannelRepository
import com.example.shine.core.model.Channel
import com.example.shine.core.model.SyncStatus
import com.example.shine.core.testing.data.testChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeChannelRepository(
    initialChannels: List<Channel> = emptyList(),
) : ChannelRepository {

    private val channelsFlow = MutableStateFlow(initialChannels)
    private val recentChannelIdsByWorkspace = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    private var nextId = 1

    var nextError: Throwable? = null
    var getChannelsCallCount: Int = 0
        private set

    fun sendChannels(channels: List<Channel>) {
        channelsFlow.value = channels
    }

    override fun getChannelsFlow(workspaceId: String, limit: Int): Flow<List<Channel>> =
        channelsFlow.map { channels -> if (limit > 0) channels.take(limit) else channels }

    override fun getChannelFlow(id: String): Flow<Channel?> =
        channelsFlow.map { channels -> channels.find { it.id == id } }

    override fun recentChannelIdsFlow(workspaceId: String): Flow<List<String>> =
        recentChannelIdsByWorkspace.map { it[workspaceId].orEmpty() }

    override suspend fun recordRecentChannel(workspaceId: String, channelId: String) {
        recentChannelIdsByWorkspace.update { current ->
            val updated = (listOf(channelId) + current[workspaceId].orEmpty().filterNot { it == channelId })
                .take(5)
            current + (workspaceId to updated)
        }
    }

    override suspend fun getRecentChannels(workspaceId: String, limit: Int): List<Channel> {
        val sorted = channelsFlow.value
            .filter { it.syncStatus != SyncStatus.ERROR }
            .sortedByDescending { it.lastActivityAt ?: it.createdAt ?: 0L }
        return if (limit > 0) sorted.take(limit) else sorted
    }

    override suspend fun getChannels(workspaceId: String): Result<Unit> {
        getChannelsCallCount++
        return nextError?.let { Result.failure(it) } ?: Result.success(Unit)
    }

    override suspend fun getChannel(id: String, workspaceId: String): Result<Unit> =
        nextError?.let { Result.failure(it) } ?: Result.success(Unit)

    override suspend fun createChannel(name: String, workspaceId: String): Result<Unit> {
        nextError?.let { return Result.failure(it) }
        val created = testChannel(
            id = "channel-${nextId++}",
            name = name,
            isDefault = false,
            createdAt = nextId.toLong(),
        )
        channelsFlow.update { it + created }
        return Result.success(Unit)
    }

    override suspend fun deleteChannel(channelId: String): Result<Unit> {
        nextError?.let { return Result.failure(it) }
        channelsFlow.update { list -> list.filterNot { it.id == channelId } }
        return Result.success(Unit)
    }

    override suspend fun onChannelCreated(channel: Channel, workspaceId: String) {
        channelsFlow.update { it + channel }
    }

    override suspend fun clear() {
        channelsFlow.value = emptyList()
        recentChannelIdsByWorkspace.value = emptyMap()
    }
}
