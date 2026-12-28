package com.example.shine.core.testing.lock

import com.example.shine.core.data.lock.DmLockManager
import com.example.shine.core.model.DmLockState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeDmLockManager(
    initialState: DmLockState = DmLockState.UNLOCKED,
) : DmLockManager {

    private val _lockState = MutableStateFlow(initialState)
    override val lockState: StateFlow<DmLockState> = _lockState.asStateFlow()

    var unlockCalls: Int = 0
        private set

    fun setLockState(state: DmLockState) {
        _lockState.value = state
    }

    override fun unlock() {
        unlockCalls++
        _lockState.value = DmLockState.UNLOCKED
    }

    override fun suppressNextLock(durationMs: Long) = Unit
}
