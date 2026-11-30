package com.example.shine.core.testing.util

import com.example.shine.core.shortcut.AppShortcutManager

class FakeAppShortcutManager : AppShortcutManager {
    var lastUpdatedChannelId: String? = null
        private set
    var lastUpdatedChannelName: String? = null
        private set
    var removeRecentCalls: Int = 0
        private set
    var removeAllCalls: Int = 0
        private set

    override fun updateRecentChannelShortcut(channelId: String, channelName: String) {
        lastUpdatedChannelId = channelId
        lastUpdatedChannelName = channelName
    }

    override fun removeRecentChannelShortcut() {
        removeRecentCalls++
    }

    override fun removeAllDynamicShortcuts() {
        removeAllCalls++
    }
}
