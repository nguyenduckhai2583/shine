package com.example.shine.core.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.shine.core.common.crash.CrashReporter
import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import com.example.shine.core.data.repository.NotificationRepository
import com.example.shine.core.session.SessionManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.IOException

@HiltWorker
class SyncFcmTokenWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val notificationRepository: NotificationRepository,
    private val sessionManager: SessionManager,
    private val crashReporter: CrashReporter,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val token = inputData.getString(KEY_TOKEN)
        if (token.isNullOrBlank()) return Result.failure()

        if (sessionManager.getSession() == null) {
            return Result.success()
        }

        val error = notificationRepository.registerFcmToken(token).exceptionOrNull()
            ?: return Result.success()

        return if (error.isTransientError()) {
            Result.retry()
        } else {
            crashReporter.recordException(error)
            Result.failure()
        }
    }

    private fun Throwable.isTransientError(): Boolean = when (this) {
        is IOException -> true
        is AppException -> when (type) {
            AppErrorEnum.NO_INTERNET,
            AppErrorEnum.SERVER,
            -> true
            AppErrorEnum.UNKNOWN -> false
        }
        else -> false
    }

    companion object {
        const val UNIQUE_WORK_NAME = "SYNC_FCM_TOKEN"
        const val KEY_TOKEN = "fcm_token"
    }
}
