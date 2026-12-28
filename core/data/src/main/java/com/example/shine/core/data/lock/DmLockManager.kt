package com.example.shine.core.data.lock

import com.example.shine.core.model.DmLockState
import kotlinx.coroutines.flow.StateFlow

interface DmLockManager {
    val lockState: StateFlow<DmLockState>

    fun unlock()

    fun suppressNextLock(durationMs: Long = DEFAULT_SUPPRESS_DURATION_MS)

    companion object {
        const val RE_LOCK_GRACE_PERIOD_MS = 30_000L
        const val DEFAULT_SUPPRESS_DURATION_MS = 120_000L
    }
}
