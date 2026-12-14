package com.example.shine.feature.widget

import com.example.shine.core.common.di.ApplicationScope
import com.example.shine.core.data.repository.ChannelRepository
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.core.session.SessionManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ChannelsWidgetEntryPoint {
    @ApplicationScope
    fun applicationScope(): CoroutineScope
    fun sessionManager(): SessionManager
    fun channelRepository(): ChannelRepository
    fun deepLinkConfig(): DeepLinkConfig
    fun widgetRefreshScheduler(): WidgetRefreshScheduler
}
