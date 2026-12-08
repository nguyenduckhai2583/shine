package com.example.shine.core.session

import com.example.shine.core.common.di.ApplicationScope
import com.example.shine.core.common.di.IoDispatcher
import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.core.common.util.suspendRunCatching
import com.example.shine.core.model.AuthState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Observes session invalidation ([AuthState.Authenticated]/[AuthState.SelectWorkspace] -> [AuthState.Unauthenticated])
 * and executes all registered [SessionCleanupTask]s.
 */
@Singleton
class SessionCleaner @Inject constructor(
    private val sessionManager: SessionManager,
    private val cleanupTasks: Set<@JvmSuppressWildcards SessionCleanupTask>,
    @ApplicationScope private val scope: CoroutineScope,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AppStartupTask {
    private var job: Job? = null

    override fun start() {
        if (job?.isActive == true) return
        job = scope.launch(ioDispatcher) {
            var previousState: AuthState? = null
            sessionManager.authState.collect { currentState ->
                val wasActive =
                    previousState == AuthState.Authenticated || previousState == AuthState.SelectWorkspace
                if (wasActive && currentState == AuthState.Unauthenticated) {
                    performCleanup()
                }
                previousState = currentState
            }
        }
    }

    suspend fun performCleanup() {
        cleanupTasks.forEach { task ->
            suspendRunCatching { task.cleanUp() }
        }
    }
}
