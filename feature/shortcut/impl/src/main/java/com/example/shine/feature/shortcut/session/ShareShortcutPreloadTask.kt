package com.example.shine.feature.shortcut.session

import com.example.shine.core.data.repository.ChannelRepository
import com.example.shine.core.data.repository.DirectMessageRepository
import com.example.shine.core.model.Conversation
import com.example.shine.core.session.SessionPreloadTask
import com.example.shine.feature.shortcut.api.AppShortcutManager
import com.example.shine.feature.shortcut.api.ShareShortcutTarget
import com.example.shine.feature.shortcut.api.ShortcutConstants
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShareShortcutPreloadTask @Inject constructor(
    private val channelRepository: ChannelRepository,
    private val directMessageRepository: DirectMessageRepository,
    private val shortcutManager: AppShortcutManager,
) : SessionPreloadTask {

    override val awaitCompletion: Boolean = false

    override suspend fun preload(workspaceId: String) {
        val conversations: List<Conversation> =
            channelRepository.getRecentChannels(
                workspaceId = workspaceId,
                limit = ShortcutConstants.MAX_SHARE_SHORTCUTS,
            ) + directMessageRepository.getRecentDirectMessages(
                limit = ShortcutConstants.MAX_SHARE_SHORTCUTS,
            )

        val topTargets = conversations
            .sortedWith(
                compareByDescending<Conversation> { it.lastUpdatedAt }
                    .thenBy { it.name.lowercase() },
            )
            .take(ShortcutConstants.MAX_SHARE_SHORTCUTS)
            .map { conversation ->
                ShareShortcutTarget(
                    id = conversation.id,
                    name = conversation.name,
                    type = conversation.type,
                )
            }

        shortcutManager.updateShareShortcuts(topTargets)
    }
}
