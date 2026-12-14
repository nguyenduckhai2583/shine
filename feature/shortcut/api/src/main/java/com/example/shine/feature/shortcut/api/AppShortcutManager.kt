package com.example.shine.feature.shortcut.api

interface AppShortcutManager {
    fun updateRecentChannelShortcut(channelId: String, channelName: String)
    fun removeRecentChannelShortcut()
    suspend fun updateShareShortcuts(targets: List<ShareShortcutTarget>)
    fun removeShareShortcuts()
    fun removeAllDynamicShortcuts()
}
