package com.example.shine.core.widget

import com.example.shine.core.model.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeWidgetDelegate(
    initialChannels: List<Channel> = emptyList(),
) : WidgetDelegate {

    private val channelsFlow = MutableStateFlow(initialChannels)

    var nextError: Throwable? = null
    var refreshChannelsCallCount: Int = 0
        private set
    var lastRefreshedWorkspaceId: String? = null
        private set

    override suspend fun getRecentChannels(workspaceId: String, limit: Int): List<Channel> =
        if (limit > 0) channelsFlow.value.take(limit) else channelsFlow.value

    override fun observeRecentChannels(workspaceId: String, limit: Int): Flow<List<Channel>> =
        channelsFlow.map { channels -> if (limit > 0) channels.take(limit) else channels }

    override suspend fun refreshChannels(workspaceId: String): Result<Unit> {
        refreshChannelsCallCount++
        lastRefreshedWorkspaceId = workspaceId
        return nextError?.let { Result.failure(it) } ?: Result.success(Unit)
    }
}
