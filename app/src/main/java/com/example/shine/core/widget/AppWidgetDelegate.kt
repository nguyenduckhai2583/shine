package com.example.shine.core.widget

import com.example.shine.core.data.repository.ChannelRepository
import com.example.shine.core.model.Channel
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppWidgetDelegate @Inject constructor(
    private val channelRepository: ChannelRepository,
) : WidgetDelegate {

    override suspend fun getRecentChannels(workspaceId: String, limit: Int): List<Channel> =
        channelRepository.getRecentChannels(workspaceId = workspaceId, limit = limit)

    override fun observeRecentChannels(workspaceId: String, limit: Int): Flow<List<Channel>> =
        channelRepository.getChannelsFlow(workspaceId = workspaceId, limit = limit)

    override suspend fun refreshChannels(workspaceId: String): Result<Unit> =
        channelRepository.getChannels(workspaceId)
}
