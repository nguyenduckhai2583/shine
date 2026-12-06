package com.example.shine.core.shortcut

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.feature.channel.api.ChannelIntent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppShortcutManagerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val deepLinkConfig: DeepLinkConfig,
) : AppShortcutManager {

    override fun updateRecentChannelShortcut(channelId: String, channelName: String) {
        val intent = createChannelShortcutIntent(
            context = context,
            host = deepLinkConfig.host,
            channelId = channelId,
        )

        val formattedName = if (channelName.startsWith("#")) channelName else "#$channelName"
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

    override fun removeAllDynamicShortcuts() {
        ShortcutManagerCompat.removeAllDynamicShortcuts(context)
    }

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
