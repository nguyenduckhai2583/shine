package com.example.shine.feature.shortcut.api

interface AppShortcutManager {
    fun updateRecentChannelShortcut(channelId: String, channelName: String)
    fun removeRecentChannelShortcut()
    suspend fun updateShareShortcuts(targets: List<ShareShortcutTarget>)
    suspend fun ensureConversationShortcut(target: ShareShortcutTarget): PublishedConversationShortcut
    fun removeShareShortcuts()
    fun removeAllDynamicShortcuts()
}
