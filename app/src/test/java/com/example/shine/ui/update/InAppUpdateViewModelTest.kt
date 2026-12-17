package com.example.shine.ui.update

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.example.shine.core.model.AppRemoteConfig
import com.example.shine.core.testing.repository.FakeRemoteConfigRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.update.AppVersionProvider
import com.example.shine.update.InAppUpdateCheckResult
import com.example.shine.update.InAppUpdateManager
import com.example.shine.update.InAppUpdateRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

class InAppUpdateViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val remoteConfigRepository = FakeRemoteConfigRepository()
    private val inAppUpdateManager = FakeInAppUpdateManager()
    private var currentVersionCode: Long = 1L

    private fun createViewModel() = InAppUpdateViewModel(
        remoteConfigRepository = remoteConfigRepository,
        appVersionProvider = AppVersionProvider { currentVersionCode },
        inAppUpdateManager = inAppUpdateManager,
    )

    @Test
    fun isForceUpdateRequired_isTrueWhenVersionBelowMin_andFalseWhenAtOrAboveMin() = runTest {
        currentVersionCode = 2L
        val viewModel = createViewModel()

        assertFalse(viewModel.uiState.value.isForceUpdateRequired)

        remoteConfigRepository.setConfig(AppRemoteConfig(minVersionCode = 3L))
        assertTrue(viewModel.uiState.value.isForceUpdateRequired)

        remoteConfigRepository.setConfig(AppRemoteConfig(minVersionCode = 2L))
        assertFalse(viewModel.uiState.value.isForceUpdateRequired)
    }

    @Test
    fun forceUpdate_whenImmediateAvailable_emitsLaunchRequest_andShowsFallbackIfCancelled() = runTest {
        currentVersionCode = 2L
        val fakeRequest = object : InAppUpdateRequest {}
        inAppUpdateManager.nextResult = InAppUpdateCheckResult.StartImmediate(fakeRequest)
        val viewModel = createViewModel()

        remoteConfigRepository.setConfig(AppRemoteConfig(minVersionCode = 5L))
        assertEquals(fakeRequest, viewModel.uiState.value.pendingLaunchRequest)
        assertFalse(viewModel.uiState.value.showForceUpdateFallback)

        // Resuming while update flow is active should not trigger duplicate check
        val callsBeforeResume = inAppUpdateManager.checkCalls
        viewModel.onAppResumed()
        assertEquals(callsBeforeResume, inAppUpdateManager.checkCalls)

        @Suppress("UNCHECKED_CAST")
        val launcher = mock(ActivityResultLauncher::class.java) as ActivityResultLauncher<IntentSenderRequest>
        viewModel.launchUpdateRequest(fakeRequest, launcher)
        assertNull(viewModel.uiState.value.pendingLaunchRequest)

        viewModel.onUpdateFlowResult(isSuccess = false)
        assertTrue(viewModel.uiState.value.showForceUpdateFallback)
    }

    @Test
    fun forceUpdate_whenUnavailable_showsFallbackDialog() = runTest {
        currentVersionCode = 2L
        inAppUpdateManager.nextResult = InAppUpdateCheckResult.Unavailable
        val viewModel = createViewModel()

        remoteConfigRepository.setConfig(AppRemoteConfig(minVersionCode = 5L))

        assertTrue(viewModel.uiState.value.isForceUpdateRequired)
        assertTrue(viewModel.uiState.value.showForceUpdateFallback)
    }

    @Test
    fun flexibleUpdate_whenDownloaded_updatesUiStateAndCompletes() = runTest {
        val viewModel = createViewModel()
        assertFalse(viewModel.uiState.value.isFlexibleUpdateDownloaded)

        inAppUpdateManager.emitDownloaded()
        assertTrue(viewModel.uiState.value.isFlexibleUpdateDownloaded)

        viewModel.onCompleteFlexibleUpdate()
        assertEquals(1, inAppUpdateManager.completeUpdateCalls)
    }

    private class FakeInAppUpdateManager : InAppUpdateManager {
        private val downloadedFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        var nextResult: InAppUpdateCheckResult = InAppUpdateCheckResult.NoUpdate
        var startUpdateFlowReturn: Boolean = true
        var checkCalls: Int = 0
            private set
        var completeUpdateCalls: Int = 0
            private set

        suspend fun emitDownloaded() {
            downloadedFlow.emit(Unit)
        }

        override fun observeInstallDownloaded(): Flow<Unit> = downloadedFlow

        override suspend fun checkForUpdate(isForceUpdateRequired: Boolean): InAppUpdateCheckResult {
            checkCalls++
            return nextResult
        }

        override fun startUpdateFlow(
            request: InAppUpdateRequest,
            launcher: ActivityResultLauncher<IntentSenderRequest>,
        ): Boolean = startUpdateFlowReturn

        override suspend fun completeUpdate() {
            completeUpdateCalls++
        }
    }
}
