package com.example.shine.core.testing.util

import com.example.shine.feature.shortcut.api.AppShortcutManager
import com.example.shine.feature.shortcut.api.ShareShortcutTarget

class FakeAppShortcutManager : AppShortcutManager {
    var lastUpdatedChannelId: String? = null
        private set
    var lastUpdatedChannelName: String? = null
        private set
    var lastShareTargets: List<ShareShortcutTarget> = emptyList()
        private set
    var updateShareCalls: Int = 0
        private set
    var removeRecentCalls: Int = 0
        private set
    var removeShareCalls: Int = 0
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

    override suspend fun updateShareShortcuts(targets: List<ShareShortcutTarget>) {
        updateShareCalls++
        lastShareTargets = targets
    }

    override fun removeShareShortcuts() {
        removeShareCalls++
    }

    override fun removeAllDynamicShortcuts() {
        removeAllCalls++
    }
}
