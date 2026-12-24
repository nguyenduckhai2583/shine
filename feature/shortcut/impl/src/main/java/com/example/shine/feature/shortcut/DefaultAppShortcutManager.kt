package com.example.shine.feature.shortcut

import android.content.Context
import androidx.core.app.Person
import androidx.core.content.LocusIdCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.shine.core.common.di.IoDispatcher
import com.example.shine.core.model.ConversationType
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.feature.channel.api.ChannelIntent
import com.example.shine.feature.dm.api.DmIntent
import com.example.shine.feature.shortcut.api.AppShortcutManager
import com.example.shine.feature.shortcut.api.PublishedConversationShortcut
import com.example.shine.feature.shortcut.api.ShareShortcutTarget
import com.example.shine.feature.shortcut.api.ShortcutConstants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class DefaultAppShortcutManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val deepLinkConfig: DeepLinkConfig,
    private val iconLoader: ShareShortcutIconLoader,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AppShortcutManager {

    override fun updateRecentChannelShortcut(channelId: String, channelName: String) {
        val intent = ChannelIntent.create(
            context = context,
            host = deepLinkConfig.host,
            channelId = channelId,
        )

        val formattedName = formatChannelName(channelName)
        val shortcut = ShortcutInfoCompat.Builder(context, ShortcutConstants.SHORTCUT_ID_RECENT_CHANNEL)
            .setShortLabel(formattedName.take(12))
            .setLongLabel(context.getString(R.string.shortcut_recent_channel_long, formattedName))
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_channel))
            .setIntent(intent)
            .setRank(0)
            .build()

        ShortcutManagerCompat.pushDynamicShortcut(context, shortcut)
    }

    override fun removeRecentChannelShortcut() {
        ShortcutManagerCompat.removeDynamicShortcuts(
            context,
            listOf(ShortcutConstants.SHORTCUT_ID_RECENT_CHANNEL),
        )
    }

    override suspend fun updateShareShortcuts(targets: List<ShareShortcutTarget>) = withContext(ioDispatcher) {
        val limitedTargets = targets
            .asSequence()
            .filter { (_, _, type) -> type != ConversationType.THREAD }
            .take(ShortcutConstants.MAX_SHARE_SHORTCUTS)
            .toList()
        val desiredIds = limitedTargets.asSequence().map(::shareShortcutId).toSet()

        val staleShareIds = currentDynamicShareShortcuts()
            .asSequence()
            .map { it.id }
            .filterNot { it in desiredIds }
            .toList()
        if (staleShareIds.isNotEmpty()) {
            ShortcutManagerCompat.removeDynamicShortcuts(context, staleShareIds)
        }

        if (limitedTargets.isEmpty()) return@withContext

        val targetsWithIcons = coroutineScope {
            limitedTargets.map { target ->
                async { target to iconLoader.loadIcon(target) }
            }.awaitAll()
        }

        targetsWithIcons.forEachIndexed { index, (target, icon) ->
            val shortcut = buildConversationShortcut(
                target = target,
                icon = icon,
                includeShareTarget = true,
                rank = index + 1,
            )
            ShortcutManagerCompat.pushDynamicShortcut(context, shortcut)
        }
    }

    override suspend fun ensureConversationShortcut(
        target: ShareShortcutTarget,
    ): PublishedConversationShortcut = withContext(ioDispatcher) {
        require(target.type != ConversationType.THREAD) {
            "Unsupported conversation shortcut type: ${target.type}"
        }

        val shortcutId = shareShortcutId(target)
        val icon = iconLoader.loadIcon(target)
        val existingShareShortcut = currentDynamicShareShortcuts().firstOrNull { it.id == shortcutId }
        val alreadyDynamicShare = existingShareShortcut != null

        val shortcut = buildConversationShortcut(
            target = target,
            icon = icon,
            includeShareTarget = alreadyDynamicShare,
            rank = existingShareShortcut?.rank ?: 0,
        )
        ShortcutManagerCompat.pushDynamicShortcut(context, shortcut)

        PublishedConversationShortcut(id = shortcutId, icon = icon)
    }

    override fun removeShareShortcuts() {
        val shareIds = currentDynamicShareShortcuts().map { it.id }
        if (shareIds.isEmpty()) return
        ShortcutManagerCompat.removeDynamicShortcuts(context, shareIds)
    }

    override fun removeAllDynamicShortcuts() {
        val allIds = runCatching {
            ShortcutManagerCompat.getShortcuts(
                context,
                ShortcutManagerCompat.FLAG_MATCH_DYNAMIC or ShortcutManagerCompat.FLAG_MATCH_CACHED,
            ).map { it.id }
        }.getOrDefault(emptyList())

        ShortcutManagerCompat.removeAllDynamicShortcuts(context)
        if (allIds.isNotEmpty()) {
            ShortcutManagerCompat.removeLongLivedShortcuts(context, allIds)
        }
    }

    private fun buildConversationShortcut(
        target: ShareShortcutTarget,
        icon: IconCompat,
        includeShareTarget: Boolean,
        rank: Int,
    ): ShortcutInfoCompat {
        val shortcutId = shareShortcutId(target)
        val displayName = when (target.type) {
            ConversationType.CHANNEL -> formatChannelName(target.name)

            ConversationType.DIRECT,
            ConversationType.GROUP,
            ConversationType.THREAD,
            -> target.name.ifBlank { "?" }
        }
        val intent = when (target.type) {
            ConversationType.CHANNEL -> ChannelIntent.create(
                context = context,
                host = deepLinkConfig.host,
                channelId = target.id,
            )

            ConversationType.DIRECT,
            ConversationType.GROUP,
            -> DmIntent.create(
                context = context,
                host = deepLinkConfig.host,
                dmId = target.id,
            )

            ConversationType.THREAD -> error("Unsupported share shortcut type: ${target.type}")
        }
        val person = Person.Builder()
            .setName(displayName)
            .setKey(shortcutId)
            .setIcon(icon)
            .setImportant(true)
            .build()

        return ShortcutInfoCompat.Builder(context, shortcutId)
            .setShortLabel(displayName.take(MAX_CONVERSATION_SHORT_LABEL_LENGTH))
            .setLongLabel(displayName)
            .setIcon(icon)
            .setIntent(intent)
            .setLongLived(true)
            .setIsConversation()
            .setLocusId(LocusIdCompat(shortcutId))
            .setPerson(person)
            .setRank(rank)
            .apply {
                if (includeShareTarget) {
                    setCategories(setOf(ShortcutConstants.SHARE_TARGET_CATEGORY))
                }
            }
            .build()
    }

    private fun currentDynamicShareShortcuts(): List<ShortcutInfoCompat> = runCatching {
        ShortcutManagerCompat.getShortcuts(
            context,
            ShortcutManagerCompat.FLAG_MATCH_DYNAMIC,
        ).filter { ShortcutConstants.SHARE_TARGET_CATEGORY in it.categories.orEmpty() }
    }.getOrDefault(emptyList())

    private fun shareShortcutId(target: ShareShortcutTarget): String = when (target.type) {
        ConversationType.CHANNEL -> "${ShortcutConstants.SHARE_CHANNEL_ID_PREFIX}${target.id}"

        ConversationType.DIRECT,
        ConversationType.GROUP,
        ConversationType.THREAD,
        -> "${ShortcutConstants.SHARE_DM_ID_PREFIX}${target.id}"
    }

    private fun formatChannelName(name: String): String = if (name.startsWith("#")) name else "#$name"

    private companion object {
        const val MAX_CONVERSATION_SHORT_LABEL_LENGTH = 25
    }
}
