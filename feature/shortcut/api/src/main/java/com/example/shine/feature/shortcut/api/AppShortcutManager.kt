package com.example.shine.feature.shortcut.api

interface AppShortcutManager {
    fun updateRecentChannelShortcut(channelId: String, channelName: String)
    fun removeRecentChannelShortcut()
    suspend fun updateShareShortcuts(targets: List<ShareShortcutTarget>)
    fun removeShareShortcuts()
    fun removeAllDynamicShortcuts()

    companion object {
        const val SHORTCUT_ID_RECENT_CHANNEL = "recent_channel"
        const val SHARE_TARGET_CATEGORY = "com.example.shine.category.SHARE_TARGET"
        const val SHARE_CHANNEL_ID_PREFIX = "share_channel_"
        const val SHARE_DM_ID_PREFIX = "share_dm_"
        const val MAX_SHARE_SHORTCUTS = 4
        const val DEFAULT_DM_AVATAR_URL =
            "https://images.pexels.com/photos/37567214/pexels-photo-37567214.jpeg?_gl=1*136d79q*_ga*MTc0NjkzMTEzNi4xNzk2NzEyNDMw*_ga_8JE65Q40S6*czE3OTY3MTI0MzAkbzEkZzEkdDE3OTY3MTI0MzckajUzJGwwJGgw"

        const val EXTRA_SHORTCUT_ACTION = "shortcut_action"
        const val EXTRA_CHANNEL_ID = "channel_id"
        const val ACTION_OPEN_PROFILE = "open_profile"
        const val ACTION_OPEN_CHANNEL = "open_channel"
    }
}
