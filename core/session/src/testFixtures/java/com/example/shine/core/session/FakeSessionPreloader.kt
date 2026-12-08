package com.example.shine.core.session

class FakeSessionPreloader : SessionPreloader {
    var preloadedWorkspaceIds: List<String> = emptyList()
        private set

    var resetCalls: Int = 0
        private set

    var onPreload: (suspend (String) -> Unit)? = null

    override suspend fun preloadIfNeeded(workspaceId: String) {
        preloadedWorkspaceIds = preloadedWorkspaceIds + workspaceId
        onPreload?.invoke(workspaceId)
    }

    override fun reset() {
        resetCalls++
    }
}
