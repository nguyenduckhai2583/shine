package com.example.shine.feature.workspace

import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import com.example.shine.core.testing.domain.FakeSignOutUseCase
import com.example.shine.core.testing.repository.FakeWorkspaceRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.feature.shortcut.api.FakeAppShortcutManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WorkspaceListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val workspaceRepository = FakeWorkspaceRepository()
    private val shortcutManager = FakeAppShortcutManager()
    private val signOutUseCase = FakeSignOutUseCase()

    @Test
    fun workspacesLoaded_onInit_exposesWorkspacesAndDefaultSelection() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals(2, state.workspaces.size)
        assertEquals("ws-1", state.selectedWorkspaceId)
        assertFalse(state.isLoading)
    }

    @Test
    fun workspaceTapped_updatesSelectedWorkspaceId() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.onSelectWorkspace("ws-2")

        assertEquals("ws-2", viewModel.uiState.value.selectedWorkspaceId)
    }

    @Test
    fun workspaceSelected_whenConfirmed_submitsSelection() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.onSelectWorkspace("ws-2")
        viewModel.confirmSelection()

        val state = viewModel.uiState.value
        assertTrue(state.isSubmitting)
        assertFalse(state.canSubmit)
        assertEquals("ws-2", workspaceRepository.selectedWorkspaceId.value)
    }

    @Test
    fun signOut_whenInvoked_clearsShortcutsAndSignsOut() = runTest {
        val viewModel = createViewModel()

        viewModel.signOut()

        assertTrue(signOutUseCase.isSignedOut)
        assertEquals(1, shortcutManager.removeAllCalls)
    }

    @Test
    fun fetchWorkspaces_whenFailing_exposesErrorMessage() = runTest {
        workspaceRepository.nextError = AppException(AppErrorEnum.NO_INTERNET)
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertNotNull(viewModel.uiState.value.errorMessage)
    }

    private fun createViewModel() = WorkspaceListViewModel(
        workspaceRepository = workspaceRepository,
        signOutUseCase = signOutUseCase,
        shortcutManager = shortcutManager,
    )
}
