package com.example.shine.feature.notification

import com.example.shine.core.common.startup.AppStartupTask
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationStartupTask @Inject constructor(
    private val channelManager: NotificationChannelManager,
) : AppStartupTask {

    override fun start() {
        channelManager.ensureChannels()
    }
}
