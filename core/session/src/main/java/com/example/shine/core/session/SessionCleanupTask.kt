package com.example.shine.core.session

fun interface SessionCleanupTask {
    suspend fun cleanUp()
}
