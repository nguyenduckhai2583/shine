package com.example.shine.feature.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.shine.feature.widget.utils.WidgetConstants
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

interface WidgetRefreshScheduler {
    fun schedule()
    suspend fun scheduleIfActive()
    fun enqueueImmediateRefresh()
    fun cancel()
}

@Singleton
internal class DefaultWidgetRefreshScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : WidgetRefreshScheduler {
    private val workManager by lazy { WorkManager.getInstance(context) }

    override fun schedule() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<ChannelsWidgetRefreshWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WidgetConstants.PERIODIC_15_MIN_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest,
        )
    }

    override suspend fun scheduleIfActive() {
        val hasWidgets = runCatching {
            GlanceAppWidgetManager(context)
                .getGlanceIds(ChannelsGlanceWidget::class.java)
                .isNotEmpty()
        }.getOrDefault(false)
        if (hasWidgets) {
            schedule()
        }
    }

    override fun enqueueImmediateRefresh() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<ChannelsWidgetRefreshWorker>()
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniqueWork(
            WidgetConstants.IMMEDIATE_REFRESH_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    override fun cancel() {
        workManager.cancelUniqueWork(WidgetConstants.PERIODIC_15_MIN_WORK_NAME)
        workManager.cancelUniqueWork(WidgetConstants.IMMEDIATE_REFRESH_WORK_NAME)
    }
}
