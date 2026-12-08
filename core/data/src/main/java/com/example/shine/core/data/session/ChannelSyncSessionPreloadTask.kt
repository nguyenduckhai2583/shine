package com.example.shine.core.data.session

import com.example.shine.core.data.sync.ChannelSyncScheduler
import com.example.shine.core.session.SessionPreloadTask
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChannelSyncSessionPreloadTask @Inject constructor(
    private val channelSyncScheduler: ChannelSyncScheduler,
) : SessionPreloadTask {

    override val awaitCompletion: Boolean = false

    override suspend fun preload(workspaceId: String) {
        channelSyncScheduler.scheduleDailySync()
    }
}
