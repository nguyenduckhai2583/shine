package com.example.shine.crashlytics

import com.example.shine.BuildConfig
import com.example.shine.core.analytics.AnalyticsTracker
import com.example.shine.core.analytics.CrashReporter
import com.example.shine.core.common.di.ApplicationScope
import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.core.session.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Attaches build environment metadata and keeps Firebase Crashlytics user/workspace identifiers
 * synchronized with the active [SessionManager] state.
 */
@Singleton
class CrashlyticsStartupTask @Inject constructor(
    private val crashReporter: CrashReporter,
    private val analyticsTracker: AnalyticsTracker,
    private val sessionManager: SessionManager,
    @ApplicationScope private val scope: CoroutineScope,
) : AppStartupTask {

    private var syncJob: Job? = null

    override fun start() {
        if (syncJob?.isActive == true) return

        crashReporter.setCustomKey(KEY_APP_ENV, BuildConfig.APP_ENV)
        crashReporter.setCustomKey(KEY_BUILD_TYPE, BuildConfig.BUILD_TYPE)

        syncJob = scope.launch {
            sessionManager.session
                .map { session -> session?.user?.id to session?.workspaceId }
                .distinctUntilChanged()
                .collect { (userId, workspaceId) ->
                    crashReporter.setUserId(userId)
                    analyticsTracker.setUserId(userId)
                    crashReporter.setCustomKey(KEY_WORKSPACE_ID, workspaceId.orEmpty())
                }
        }
    }

    companion object {
        const val KEY_APP_ENV = "app_env"
        const val KEY_BUILD_TYPE = "build_type"
        const val KEY_WORKSPACE_ID = "workspace_id"
    }
}
