package com.example.shine.core.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.example.shine.core.model.isSignedIn
import dagger.hilt.android.EntryPointAccessors

class ChannelsGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ChannelsGlanceWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ChannelsWidgetEntryPoint::class.java,
        )
        if (entryPoint.sessionManager().currentSession().isSignedIn) {
            entryPoint.widgetRefreshScheduler().schedule()
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ChannelsWidgetEntryPoint::class.java,
        )
        entryPoint.widgetRefreshScheduler().cancel()
    }
}
