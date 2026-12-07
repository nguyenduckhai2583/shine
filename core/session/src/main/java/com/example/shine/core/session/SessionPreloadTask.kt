package com.example.shine.core.session

interface SessionPreloadTask {
    /**
     * When true, [SessionPreloader.preloadIfNeeded] awaits this task before returning.
     * When false, this task is launched fire-and-forget on the application scope.
     */
    val awaitCompletion: Boolean get() = true

    suspend fun preload(workspaceId: String)
}
