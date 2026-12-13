package com.example.shine.core.shortcut

import com.example.shine.core.model.Channel
import com.example.shine.core.model.DirectMessage

interface ShortcutDelegate {
    suspend fun getRecentChannels(workspaceId: String, limit: Int): List<Channel>
    suspend fun getRecentDirectMessages(limit: Int): List<DirectMessage>
}
