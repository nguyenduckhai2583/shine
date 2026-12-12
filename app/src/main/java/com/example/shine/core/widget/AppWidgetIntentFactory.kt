package com.example.shine.core.widget

import android.content.Context
import android.content.Intent
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.feature.channel.api.ChannelIntent
import com.example.shine.feature.home.api.HomeIntent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppWidgetIntentFactory @Inject constructor(
    @ApplicationContext private val context: Context,
    private val deepLinkConfig: DeepLinkConfig,
) : WidgetIntentFactory {

    override fun homeIntent(): Intent =
        HomeIntent.create(context)

    override fun channelIntent(channelId: String): Intent =
        ChannelIntent.create(
            context = context,
            host = deepLinkConfig.host,
            channelId = channelId,
        )
}
