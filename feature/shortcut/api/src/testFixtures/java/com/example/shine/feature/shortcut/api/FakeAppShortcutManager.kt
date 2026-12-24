package com.example.shine.feature.shortcut.api

class FakeAppShortcutManager : AppShortcutManager {
    var lastUpdatedChannelId: String? = null
        private set
    var lastUpdatedChannelName: String? = null
        private set
    var lastShareTargets: List<ShareShortcutTarget> = emptyList()
        private set
    var lastEnsuredConversationTarget: ShareShortcutTarget? = null
        private set
    var ensureConversationCalls: Int = 0
        private set
    var nextEnsureConversationError: Throwable? = null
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

    override suspend fun ensureConversationShortcut(
        target: ShareShortcutTarget,
    ): PublishedConversationShortcut {
        ensureConversationCalls++
        lastEnsuredConversationTarget = target
        nextEnsureConversationError?.let { error ->
            nextEnsureConversationError = null
            throw error
        }
        return PublishedConversationShortcut(id = "${ShortcutConstants.SHARE_DM_ID_PREFIX}${target.id}")
    }

    override fun removeShareShortcuts() {
        removeShareCalls++
    }

    override fun removeAllDynamicShortcuts() {
        removeAllCalls++
    }
}
