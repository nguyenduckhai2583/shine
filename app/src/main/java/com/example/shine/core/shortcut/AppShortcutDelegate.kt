package com.example.shine.core.shortcut

import com.example.shine.core.data.repository.ChannelRepository
import com.example.shine.core.data.repository.DirectMessageRepository
import com.example.shine.core.model.Channel
import com.example.shine.core.model.DirectMessage
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppShortcutDelegate @Inject constructor(
    private val channelRepository: ChannelRepository,
    private val directMessageRepository: DirectMessageRepository,
) : ShortcutDelegate {

    override suspend fun getRecentChannels(workspaceId: String, limit: Int): List<Channel> =
        channelRepository.getRecentChannels(workspaceId = workspaceId, limit = limit)

    override suspend fun getRecentDirectMessages(limit: Int): List<DirectMessage> =
        directMessageRepository.getRecentDirectMessages(limit = limit)
}
