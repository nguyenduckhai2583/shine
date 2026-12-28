package com.example.shine.feature.dm.lock

import androidx.biometric.BiometricPrompt
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.model.DmLockState
import com.example.shine.core.testing.lock.FakeDmLockManager
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.feature.dm.R
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DmLockViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var lockManager: FakeDmLockManager
    private lateinit var viewModel: DmLockViewModel

    @Before
    fun setUp() {
        lockManager = FakeDmLockManager(initialState = DmLockState.LOCKED)
        viewModel = DmLockViewModel(lockManager)
    }

    @Test
    fun lockState_delegatesFromDmLockManager() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(DmLockState.LOCKED, viewModel.uiState.value.lockState)

        lockManager.setLockState(DmLockState.UNLOCKED)
        assertEquals(DmLockState.UNLOCKED, viewModel.uiState.value.lockState)
    }

    @Test
    fun onUnlockSucceeded_unlocksManagerAndClearsError() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }
        viewModel.onUnlockError(BiometricPrompt.ERROR_LOCKOUT)

        viewModel.onUnlockSucceeded()

        assertEquals(1, lockManager.unlockCalls)
        assertEquals(DmLockState.UNLOCKED, viewModel.uiState.value.lockState)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun onUnlockError_whenLockout_exposesLockoutMessage() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.onUnlockError(BiometricPrompt.ERROR_LOCKOUT)

        assertEquals(UiText.Resource(R.string.dm_lock_error_lockout), viewModel.uiState.value.errorMessage)
    }

    @Test
    fun onUnlockError_whenLockoutPermanent_exposesPermanentLockoutMessage() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.onUnlockError(BiometricPrompt.ERROR_LOCKOUT_PERMANENT)

        assertEquals(UiText.Resource(R.string.dm_lock_error_lockout_permanent), viewModel.uiState.value.errorMessage)
    }

    @Test
    fun onUnlockError_whenOtherError_exposesGenericMessage() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.onUnlockError(BiometricPrompt.ERROR_HW_UNAVAILABLE)

        assertEquals(UiText.Resource(R.string.dm_lock_error_generic), viewModel.uiState.value.errorMessage)
    }

    @Test
    fun onUnlockError_whenUserCanceled_leavesErrorNull() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.onUnlockError(BiometricPrompt.ERROR_USER_CANCELED)

        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun onClearError_clearsErrorMessage() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }
        viewModel.onUnlockError(BiometricPrompt.ERROR_LOCKOUT)

        viewModel.onClearError()

        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun errorDisplayed_whenUnlockedExternallyAndRelocked_clearsStaleErrorMessage() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }
        viewModel.onUnlockError(BiometricPrompt.ERROR_LOCKOUT)

        lockManager.setLockState(DmLockState.UNLOCKED)
        lockManager.setLockState(DmLockState.LOCKED)

        assertNull(viewModel.uiState.value.errorMessage)
    }
}
