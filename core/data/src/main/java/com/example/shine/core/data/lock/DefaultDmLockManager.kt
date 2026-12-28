package com.example.shine.core.data.lock

import com.example.shine.core.common.di.ApplicationScope
import com.example.shine.core.common.di.MainDispatcher
import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.core.common.util.AppLifecycleMonitor
import com.example.shine.core.data.repository.DmLockRepository
import com.example.shine.core.data.time.ElapsedTimeProvider
import com.example.shine.core.model.BiometricAvailability
import com.example.shine.core.model.DmLockState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultDmLockManager @Inject constructor(
    private val dmLockRepository: DmLockRepository,
    private val appLifecycleMonitor: AppLifecycleMonitor,
    private val elapsedTimeProvider: ElapsedTimeProvider,
    @ApplicationScope private val scope: CoroutineScope,
    @MainDispatcher private val mainDispatcher: CoroutineDispatcher,
) : DmLockManager,
    AppStartupTask {

    private val _lockState = MutableStateFlow(DmLockState.LOADING)
    override val lockState: StateFlow<DmLockState> = _lockState.asStateFlow()

    private var isLockEnabled: Boolean? = null
    private var cachedAvailability: BiometricAvailability = BiometricAvailability.AVAILABLE
    private var isSessionUnlocked: Boolean = false
    private var backgroundedAtMs: Long? = null
    private var suppressUntilMs: Long? = null
    private var startJob: Job? = null

    override fun start() {
        if (startJob?.isActive == true) return
        startJob = scope.launch(mainDispatcher) {
            launch { observeLockPreference() }
            launch { observeAppLifecycle() }
        }
    }

    override fun unlock() {
        if (isLockEnabled != true) return
        backgroundedAtMs = null
        suppressUntilMs = null
        isSessionUnlocked = true
        recomputeState()
    }

    override fun suppressNextLock(durationMs: Long) {
        suppressUntilMs = elapsedTimeProvider.elapsedRealtime() + durationMs
    }

    private suspend fun observeLockPreference() {
        dmLockRepository.isDmLockEnabled
            .distinctUntilChanged()
            .collectLatest { enabled ->
                if (enabled) {
                    cachedAvailability = dmLockRepository.checkAvailability()
                } else {
                    isSessionUnlocked = false
                    backgroundedAtMs = null
                    suppressUntilMs = null
                }
                isLockEnabled = enabled
                recomputeState()
            }
    }

    private suspend fun observeAppLifecycle() {
        appLifecycleMonitor.isInForeground
            .distinctUntilChanged()
            .collectLatest { inForeground ->
                if (inForeground) onForegrounded() else onBackgrounded()
            }
    }

    private fun onBackgrounded() {
        backgroundedAtMs = elapsedTimeProvider.elapsedRealtime()
    }

    private suspend fun onForegrounded() {
        val bgAt = backgroundedAtMs.also { backgroundedAtMs = null }
        val suppressUntil = suppressUntilMs.also { suppressUntilMs = null }

        if (shouldRelock(bgAt, suppressUntil)) {
            isSessionUnlocked = false
        }
        recomputeState()

        if (isLockEnabled == true) {
            cachedAvailability = dmLockRepository.checkAvailability()
            recomputeState()
        }
    }

    private fun shouldRelock(backgroundedAt: Long?, suppressUntil: Long?): Boolean {
        if (backgroundedAt == null) return false
        val now = elapsedTimeProvider.elapsedRealtime()
        val gracePeriodExpired = (now - backgroundedAt) >= DmLockManager.RE_LOCK_GRACE_PERIOD_MS
        val suppressed = (suppressUntil != null) && (now <= suppressUntil)
        return isSessionUnlocked && (isLockEnabled == true) && gracePeriodExpired && !suppressed
    }

    private fun recomputeState() {
        val enabled = isLockEnabled
        _lockState.value = when {
            enabled == null -> DmLockState.LOADING
            !enabled || (cachedAvailability != BiometricAvailability.AVAILABLE) -> DmLockState.UNLOCKED
            isSessionUnlocked -> DmLockState.UNLOCKED
            else -> DmLockState.LOCKED
        }
    }
}
