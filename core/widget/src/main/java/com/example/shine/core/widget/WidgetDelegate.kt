package com.example.shine.core.widget

import com.example.shine.core.model.Channel
import kotlinx.coroutines.flow.Flow

interface WidgetDelegate {
    suspend fun getRecentChannels(workspaceId: String, limit: Int): List<Channel>
    fun observeRecentChannels(workspaceId: String, limit: Int): Flow<List<Channel>>
    suspend fun refreshChannels(workspaceId: String): Result<Unit>
}
