package com.example.shine.core.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

interface FcmTokenSyncScheduler {
    fun scheduleTokenSync(token: String?)

    fun cancelSync()
}

@Singleton
class WorkManagerFcmTokenSyncScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : FcmTokenSyncScheduler {
    private val workManager by lazy { WorkManager.getInstance(context) }

    override fun scheduleTokenSync(token: String?) {
        if (token.isNullOrBlank()) return

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<SyncFcmTokenWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS,
            )
            .setInputData(workDataOf(SyncFcmTokenWorker.KEY_TOKEN to token))
            .build()

        workManager.enqueueUniqueWork(
            SyncFcmTokenWorker.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    override fun cancelSync() {
        workManager.cancelUniqueWork(SyncFcmTokenWorker.UNIQUE_WORK_NAME)
    }
}
