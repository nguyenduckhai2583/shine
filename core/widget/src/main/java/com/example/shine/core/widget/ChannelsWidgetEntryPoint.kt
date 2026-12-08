package com.example.shine.core.widget

import com.example.shine.core.data.repository.ChannelRepository
import com.example.shine.core.session.SessionManager
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ChannelsWidgetEntryPoint {
    fun sessionManager(): SessionManager
    fun channelRepository(): ChannelRepository
    fun deepLinkConfig(): DeepLinkConfig
    fun widgetRefreshScheduler(): WidgetRefreshScheduler
}
