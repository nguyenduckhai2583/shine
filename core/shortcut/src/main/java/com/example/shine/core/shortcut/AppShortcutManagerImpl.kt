package com.example.shine.core.shortcut

import android.content.Context
import android.content.Intent
import androidx.core.app.Person
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.shine.core.common.di.IoDispatcher
import com.example.shine.core.model.ConversationType
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.feature.channel.api.ChannelIntent
import com.example.shine.feature.dm.api.DmIntent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppShortcutManagerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val deepLinkConfig: DeepLinkConfig,
    private val iconLoader: ShareShortcutIconLoader,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AppShortcutManager {

    override fun updateRecentChannelShortcut(channelId: String, channelName: String) {
        val intent = createChannelShortcutIntent(
            context = context,
            host = deepLinkConfig.host,
            channelId = channelId,
        )

        val formattedName = formatChannelName(channelName)
        val shortcut = ShortcutInfoCompat.Builder(context, AppShortcutManager.SHORTCUT_ID_RECENT_CHANNEL)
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
            listOf(AppShortcutManager.SHORTCUT_ID_RECENT_CHANNEL),
        )
    }

    override suspend fun updateShareShortcuts(targets: List<ShareShortcutTarget>) = withContext(ioDispatcher) {
        val limitedTargets = targets
            .asSequence()
            .filter { it.type != ConversationType.THREAD }
            .take(AppShortcutManager.MAX_SHARE_SHORTCUTS)
            .toList()
        val desiredIds = limitedTargets.map(::shareShortcutId).toSet()

        val staleShareIds = currentShareShortcutIds().filterNot { it in desiredIds }
        if (staleShareIds.isNotEmpty()) {
            ShortcutManagerCompat.removeLongLivedShortcuts(context, staleShareIds)
        }

        if (limitedTargets.isEmpty()) return@withContext

        val targetsWithIcons = coroutineScope {
            limitedTargets.map { target ->
                async { target to iconLoader.loadIcon(target) }
            }.awaitAll()
        }

        targetsWithIcons.forEachIndexed { index, (target, icon) ->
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
                .build()

            val shortcut = ShortcutInfoCompat.Builder(context, shortcutId)
                .setShortLabel(displayName.take(25))
                .setLongLabel(displayName)
                .setIcon(icon)
                .setIntent(intent)
                .setCategories(setOf(AppShortcutManager.SHARE_TARGET_CATEGORY))
                .setLongLived(true)
                .setPerson(person)
                .setRank(index + 1)
                .build()

            ShortcutManagerCompat.pushDynamicShortcut(context, shortcut)
        }
    }

    override fun removeShareShortcuts() {
        val shareIds = currentShareShortcutIds()
        if (shareIds.isEmpty()) return
        ShortcutManagerCompat.removeLongLivedShortcuts(context, shareIds)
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

    private fun currentShareShortcutIds(): List<String> = runCatching {
        ShortcutManagerCompat.getShortcuts(
            context,
            ShortcutManagerCompat.FLAG_MATCH_DYNAMIC or ShortcutManagerCompat.FLAG_MATCH_CACHED,
        )
            .map { it.id }
            .filter {
                it.startsWith(AppShortcutManager.SHARE_CHANNEL_ID_PREFIX) ||
                    it.startsWith(AppShortcutManager.SHARE_DM_ID_PREFIX)
            }
    }.getOrDefault(emptyList())

    private fun shareShortcutId(target: ShareShortcutTarget): String = when (target.type) {
        ConversationType.CHANNEL -> "${AppShortcutManager.SHARE_CHANNEL_ID_PREFIX}${target.id}"
        ConversationType.DIRECT,
        ConversationType.GROUP,
        ConversationType.THREAD,
        -> "${AppShortcutManager.SHARE_DM_ID_PREFIX}${target.id}"
    }

    private fun formatChannelName(name: String): String =
        if (name.startsWith("#")) name else "#$name"

    internal companion object {
        fun createChannelShortcutIntent(
            context: Context,
            host: String,
            channelId: String,
        ): Intent = ChannelIntent.create(
            context = context,
            host = host,
            channelId = channelId,
        ).apply {
            putExtra(AppShortcutManager.EXTRA_SHORTCUT_ACTION, AppShortcutManager.ACTION_OPEN_CHANNEL)
            putExtra(AppShortcutManager.EXTRA_CHANNEL_ID, channelId)
        }
    }
}
