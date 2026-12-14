package com.example.shine.feature.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.example.shine.core.model.isSignedIn
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch

class ChannelsGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ChannelsGlanceWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ChannelsWidgetEntryPoint::class.java,
        )
        val pendingResult = goAsync()
        entryPoint.applicationScope().launch {
            try {
                if (entryPoint.sessionManager().getSession().isSignedIn) {
                    entryPoint.widgetRefreshScheduler().schedule()
                }
            } finally {
                pendingResult.finish()
            }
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
