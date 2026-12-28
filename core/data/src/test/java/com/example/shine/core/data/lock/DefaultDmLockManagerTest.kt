package com.example.shine.core.data.lock

import com.example.shine.core.common.util.AppLifecycleMonitor
import com.example.shine.core.data.repository.DmLockRepository
import com.example.shine.core.model.BiometricAvailability
import com.example.shine.core.model.DmLockState
import com.example.shine.core.testing.repository.FakeDmLockRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultDmLockManagerTest {

    private lateinit var dmLockRepository: FakeDmLockRepository
    private lateinit var isInForeground: MutableStateFlow<Boolean>
    private lateinit var lifecycleMonitor: AppLifecycleMonitor
    private var currentElapsedMs: Long = 10_000L

    @Before
    fun setUp() {
        dmLockRepository = FakeDmLockRepository(
            initialEnabled = false,
            initialAvailability = BiometricAvailability.AVAILABLE,
        )
        isInForeground = MutableStateFlow(value = true)
        lifecycleMonitor = object : AppLifecycleMonitor {
            override val isInForeground: Flow<Boolean> = this@DefaultDmLockManagerTest.isInForeground
        }
        currentElapsedMs = 10_000L
    }

    private fun TestScope.createManager(
        repository: DmLockRepository = dmLockRepository,
    ): DefaultDmLockManager = DefaultDmLockManager(
        dmLockRepository = repository,
        appLifecycleMonitor = lifecycleMonitor,
        elapsedTimeProvider = { currentElapsedMs },
        scope = backgroundScope,
        mainDispatcher = UnconfinedTestDispatcher(),
    )

    @Test
    fun preferenceNotLoadedYet_onStart_staysLoading() = runTest(UnconfinedTestDispatcher()) {
        val pendingFlow = MutableSharedFlow<Boolean>(replay = 1)
        val pendingRepo = object : DmLockRepository {
            override val isDmLockEnabled: Flow<Boolean> = pendingFlow
            override suspend fun checkAvailability(): BiometricAvailability = BiometricAvailability.AVAILABLE
            override suspend fun setDmLockEnabled(enabled: Boolean) {
                pendingFlow.emit(enabled)
            }
        }
        val manager = createManager(repository = pendingRepo)

        manager.start()

        assertEquals(DmLockState.LOADING, manager.lockState.value)

        pendingFlow.emit(value = true)
        assertEquals(DmLockState.LOCKED, manager.lockState.value)
    }

    @Test
    fun dmLockDisabled_onStart_exposesUnlocked() = runTest(UnconfinedTestDispatcher()) {
        val manager = createManager()

        manager.start()

        assertEquals(DmLockState.UNLOCKED, manager.lockState.value)
    }

    @Test
    fun dmLockEnabledAndAvailable_onStart_exposesLocked() = runTest(UnconfinedTestDispatcher()) {
        dmLockRepository.setDmLockEnabled(true)
        val manager = createManager()

        manager.start()

        assertEquals(DmLockState.LOCKED, manager.lockState.value)
    }

    @Test
    fun locked_whenUnlockCalled_transitionsToUnlocked() = runTest(UnconfinedTestDispatcher()) {
        dmLockRepository.setDmLockEnabled(true)
        val manager = createManager()
        manager.start()

        manager.unlock()

        assertEquals(DmLockState.UNLOCKED, manager.lockState.value)
    }

    @Test
    fun unlocked_whenBackgroundedUnderGracePeriod_remainsUnlockedOnForeground() = runTest(UnconfinedTestDispatcher()) {
        dmLockRepository.setDmLockEnabled(true)
        val manager = createManager()
        manager.start()
        manager.unlock()

        isInForeground.value = false
        currentElapsedMs += 29_999L
        isInForeground.value = true

        assertEquals(DmLockState.UNLOCKED, manager.lockState.value)
    }

    @Test
    fun unlocked_whenBackgroundedPastGracePeriod_relocksOnForeground() = runTest(UnconfinedTestDispatcher()) {
        dmLockRepository.setDmLockEnabled(true)
        val manager = createManager()
        manager.start()
        manager.unlock()

        isInForeground.value = false
        currentElapsedMs += 30_000L
        isInForeground.value = true

        assertEquals(DmLockState.LOCKED, manager.lockState.value)
    }

    @Test
    fun unlocked_whenSuppressedBeforeBackground_remainsUnlockedWithinWindow() = runTest(UnconfinedTestDispatcher()) {
        dmLockRepository.setDmLockEnabled(true)
        val manager = createManager()
        manager.start()
        manager.unlock()

        manager.suppressNextLock()
        isInForeground.value = false
        currentElapsedMs += 60_000L
        isInForeground.value = true

        assertEquals(DmLockState.UNLOCKED, manager.lockState.value)
    }

    @Test
    fun slowDeviceCredentialUnlock_beforeForegroundResume_doesNotRelock() = runTest(UnconfinedTestDispatcher()) {
        dmLockRepository.setDmLockEnabled(true)
        val manager = createManager()
        manager.start()

        isInForeground.value = false
        currentElapsedMs += 35_000L
        manager.unlock()
        isInForeground.value = true

        assertEquals(DmLockState.UNLOCKED, manager.lockState.value)
    }

    @Test
    fun dmLockDisabledThenReEnabled_resetsSessionUnlockAndLocksAgain() = runTest(UnconfinedTestDispatcher()) {
        dmLockRepository.setDmLockEnabled(true)
        val manager = createManager()
        manager.start()
        manager.unlock()
        assertEquals(DmLockState.UNLOCKED, manager.lockState.value)

        dmLockRepository.setDmLockEnabled(false)
        assertEquals(DmLockState.UNLOCKED, manager.lockState.value)

        dmLockRepository.setDmLockEnabled(true)
        assertEquals(DmLockState.LOCKED, manager.lockState.value)
    }

    @Test
    fun hardwareUnavailable_evenWhenEnabled_exposesUnlocked() = runTest(UnconfinedTestDispatcher()) {
        dmLockRepository.availability = BiometricAvailability.UNAVAILABLE
        dmLockRepository.setDmLockEnabled(true)
        val manager = createManager()

        manager.start()

        assertEquals(DmLockState.UNLOCKED, manager.lockState.value)
    }

    @Test
    fun unlock_doesNotInvokeCheckAvailability() = runTest(UnconfinedTestDispatcher()) {
        var checkCalls = 0
        val countingRepo = object : DmLockRepository {
            override val isDmLockEnabled: Flow<Boolean> = MutableStateFlow(true)
            override suspend fun checkAvailability(): BiometricAvailability {
                checkCalls++
                return BiometricAvailability.AVAILABLE
            }

            override suspend fun setDmLockEnabled(enabled: Boolean) = Unit
        }
        val manager = createManager(repository = countingRepo)
        manager.start()
        val callsBeforeUnlock = checkCalls

        manager.unlock()

        assertEquals(DmLockState.UNLOCKED, manager.lockState.value)
        assertEquals(callsBeforeUnlock, checkCalls)
    }

    @Test
    fun unlock_whileLoading_doesNotBypassLockWhenEnabledArrives() = runTest(UnconfinedTestDispatcher()) {
        val pendingFlow = MutableSharedFlow<Boolean>(replay = 1)
        val pendingRepo = object : DmLockRepository {
            override val isDmLockEnabled: Flow<Boolean> = pendingFlow
            override suspend fun checkAvailability(): BiometricAvailability = BiometricAvailability.AVAILABLE
            override suspend fun setDmLockEnabled(enabled: Boolean) {
                pendingFlow.emit(enabled)
            }
        }
        val manager = createManager(repository = pendingRepo)
        manager.start()

        manager.unlock()
        pendingFlow.emit(value = true)

        assertEquals(DmLockState.LOCKED, manager.lockState.value)
    }
}
