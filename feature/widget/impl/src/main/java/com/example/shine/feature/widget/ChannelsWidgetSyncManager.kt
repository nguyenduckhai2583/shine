package com.example.shine.feature.widget

import android.content.Context
import com.example.shine.core.common.di.ApplicationScope
import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.core.data.repository.ChannelRepository
import com.example.shine.core.model.Channel
import com.example.shine.core.model.isSignedIn
import com.example.shine.core.session.SessionManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class ChannelsWidgetSyncManager @Inject constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val scope: CoroutineScope,
    private val sessionManager: SessionManager,
    private val channelRepository: ChannelRepository,
) : AppStartupTask {

    override fun start() {
        scope.launch {
            sessionManager.session
                .map { it.isSignedIn }
                .distinctUntilChanged()
                .collect {
                    ChannelsWidgetUpdater.update(context)
                }
        }

        scope.launch {
            sessionManager.workspaceId
                .flatMapLatest { workspaceId ->
                    if (workspaceId != null) {
                        channelRepository.getChannelsFlow(workspaceId, limit = MAX_WIDGET_CHANNELS)
                    } else {
                        flowOf(emptyList())
                    }
                }
                .map { channels -> channels.map(Channel::widgetSignature) }
                .distinctUntilChanged()
                .collect {
                    ChannelsWidgetUpdater.update(context)
                }
        }
    }

    private companion object {
        const val MAX_WIDGET_CHANNELS = 3
    }
}

private fun Channel.widgetSignature(): String = "${id}_${name}_$lastActivityAt"
