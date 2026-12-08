package com.example.shine.core.session

import com.example.shine.core.common.di.ApplicationScope
import com.example.shine.core.common.util.suspendRunCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates one-time session preload tasks when entering an authenticated session.
 */
interface SessionPreloader {
    suspend fun preloadIfNeeded(workspaceId: String)

    fun reset()
}

/**
 * Default [SessionPreloader] implementation: awaited tasks run concurrently in [supervisorScope];
 * fire-and-forget tasks launch on [scope].
 */
@Singleton
class DefaultSessionPreloader @Inject constructor(
    private val tasks: Set<@JvmSuppressWildcards SessionPreloadTask>,
    @ApplicationScope private val scope: CoroutineScope,
) : SessionPreloader {
    private val hasPreloaded = AtomicBoolean(false)

    override suspend fun preloadIfNeeded(workspaceId: String) {
        if (!hasPreloaded.compareAndSet(false, true)) return

        val (awaitedTasks, fireAndForgetTasks) = tasks.partition { it.awaitCompletion }

        fireAndForgetTasks.forEach { task ->
            scope.launch {
                suspendRunCatching { task.preload(workspaceId) }
            }
        }

        if (awaitedTasks.isNotEmpty()) {
            supervisorScope {
                awaitedTasks
                    .map { task -> async { suspendRunCatching { task.preload(workspaceId) } } }
                    .awaitAll()
            }
        }
    }

    override fun reset() {
        hasPreloaded.set(false)
    }
}
