package com.example.shine.core.widget

import com.example.shine.core.common.di.ApplicationScope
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
    fun widgetDelegate(): WidgetDelegate
    fun widgetIntentFactory(): WidgetIntentFactory
    fun widgetRefreshScheduler(): WidgetRefreshScheduler
}
