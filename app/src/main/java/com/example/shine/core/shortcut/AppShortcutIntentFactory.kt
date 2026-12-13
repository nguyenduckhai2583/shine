package com.example.shine.core.shortcut

import android.content.Context
import android.content.Intent
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.feature.channel.api.ChannelIntent
import com.example.shine.feature.dm.api.DmIntent
import com.example.shine.feature.home.api.HomeIntent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppShortcutIntentFactory @Inject constructor(
    @ApplicationContext private val context: Context,
    private val deepLinkConfig: DeepLinkConfig,
) : ShortcutIntentFactory {

    override fun homeIntent(): Intent =
        HomeIntent.create(
            context = context,
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP,
        )

    override fun channelIntent(channelId: String): Intent =
        ChannelIntent.create(
            context = context,
            host = deepLinkConfig.host,
            channelId = channelId,
        )

    override fun dmIntent(dmId: String): Intent =
        DmIntent.create(
            context = context,
            host = deepLinkConfig.host,
            dmId = dmId,
        )
}
