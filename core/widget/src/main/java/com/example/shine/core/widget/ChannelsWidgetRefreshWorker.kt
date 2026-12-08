package com.example.shine.core.widget

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.shine.core.data.repository.ChannelRepository
import com.example.shine.core.session.SessionManager
import com.example.shine.core.model.isSignedIn
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class ChannelsWidgetRefreshWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val channelRepository: ChannelRepository,
    private val sessionManager: SessionManager,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val session = sessionManager.getSession()
        val workspaceId = session?.workspaceId
        if (!session.isSignedIn || workspaceId == null) {
            return Result.success()
        }

        return channelRepository.getChannels(workspaceId).fold(
            onSuccess = {
                ChannelsWidgetUpdater.update(appContext)
                Result.success()
            },
            onFailure = {
                if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.failure()
            },
        )
    }

    companion object {
        const val PERIODIC_15_MIN_WORK_NAME = "PERIODIC_15_MIN_CHANNELS_WIDGET_REFRESH"
        const val IMMEDIATE_REFRESH_WORK_NAME = "IMMEDIATE_CHANNELS_WIDGET_REFRESH"
        private const val MAX_RETRY_ATTEMPTS = 3
    }
}
