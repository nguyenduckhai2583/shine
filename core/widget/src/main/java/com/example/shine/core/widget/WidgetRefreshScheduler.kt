package com.example.shine.core.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WidgetRefreshScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val workManager by lazy { WorkManager.getInstance(context) }

    fun schedule() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<ChannelsWidgetRefreshWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            ChannelsWidgetRefreshWorker.PERIODIC_15_MIN_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest,
        )
    }

    suspend fun scheduleIfActive() {
        val hasWidgets = runCatching {
            GlanceAppWidgetManager(context)
                .getGlanceIds(ChannelsGlanceWidget::class.java)
                .isNotEmpty()
        }.getOrDefault(false)
        if (hasWidgets) {
            schedule()
        }
    }

    fun enqueueImmediateRefresh() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<ChannelsWidgetRefreshWorker>()
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniqueWork(
            ChannelsWidgetRefreshWorker.IMMEDIATE_REFRESH_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    fun cancel() {
        workManager.cancelUniqueWork(ChannelsWidgetRefreshWorker.PERIODIC_15_MIN_WORK_NAME)
        workManager.cancelUniqueWork(ChannelsWidgetRefreshWorker.IMMEDIATE_REFRESH_WORK_NAME)
    }
}
