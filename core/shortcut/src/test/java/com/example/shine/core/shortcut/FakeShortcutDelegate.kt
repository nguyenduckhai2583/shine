package com.example.shine.core.shortcut

import com.example.shine.core.model.Channel
import com.example.shine.core.model.DirectMessage

class FakeShortcutDelegate(
    private val channels: List<Channel> = emptyList(),
    private val directMessages: List<DirectMessage> = emptyList(),
) : ShortcutDelegate {

    var lastChannelsWorkspaceId: String? = null
        private set
    var lastChannelsLimit: Int? = null
        private set
    var lastDirectMessagesLimit: Int? = null
        private set

    override suspend fun getRecentChannels(workspaceId: String, limit: Int): List<Channel> {
        lastChannelsWorkspaceId = workspaceId
        lastChannelsLimit = limit
        return channels.take(limit)
    }

    override suspend fun getRecentDirectMessages(limit: Int): List<DirectMessage> {
        lastDirectMessagesLimit = limit
        return directMessages.take(limit)
    }
}
