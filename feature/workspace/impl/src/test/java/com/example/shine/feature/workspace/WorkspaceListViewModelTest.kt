package com.example.shine.feature.workspace

import app.cash.turbine.test
import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import com.example.shine.core.domain.SignOutUseCaseImpl
import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.repository.FakeAuthRepository
import com.example.shine.core.testing.repository.FakeWorkspaceRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.core.testing.util.FakeAppShortcutManager
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WorkspaceListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val workspaceRepository = FakeWorkspaceRepository()
    private val authRepository = FakeAuthRepository(initialSession = testSession())
    private val shortcutManager = FakeAppShortcutManager()
    private val signOutUseCase = SignOutUseCaseImpl(authRepository, mainDispatcherRule.testDispatcher)

    @Test
    fun init_loadsWorkspacesAndSetsSelected() = runTest {
        val viewModel = WorkspaceListViewModel(workspaceRepository, signOutUseCase, shortcutManager)
        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals(2, state.workspaces.size)
            assertEquals("ws-1", state.selectedWorkspaceId)
            assertFalse(state.isLoading)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun onSelectWorkspace_changesSelectedWorkspaceId() = runTest {
        val viewModel = WorkspaceListViewModel(workspaceRepository, signOutUseCase, shortcutManager)
        viewModel.uiState.test {
            awaitItem()
            viewModel.onSelectWorkspace("ws-2")
            assertEquals("ws-2", awaitItem().selectedWorkspaceId)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun confirmSelection_callsSelectWorkspace() = runTest {
        val viewModel = WorkspaceListViewModel(workspaceRepository, signOutUseCase, shortcutManager)
        viewModel.uiState.test {
            awaitItem()
            viewModel.onSelectWorkspace("ws-2")
            awaitItem()
            viewModel.confirmSelection()
            val submittingState = awaitItem()
            assertTrue(submittingState.isSubmitting)
            assertFalse(submittingState.canSubmit)
            assertEquals("ws-2", workspaceRepository.selectedWorkspaceId.value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun signOut_invokesSignOutUseCase() = runTest {
        val viewModel = WorkspaceListViewModel(workspaceRepository, signOutUseCase, shortcutManager)
        viewModel.signOut()
        assertNull(authRepository.session.value)
        assertEquals(1, shortcutManager.removeAllCalls)
    }

    @Test
    fun fetchWorkspaces_error_setsErrorMessage() = runTest {
        workspaceRepository.nextError = AppException(AppErrorEnum.NO_INTERNET)
        val viewModel = WorkspaceListViewModel(workspaceRepository, signOutUseCase, shortcutManager)
        viewModel.uiState.test {
            val state = awaitItem()
            assertNotNull(state.errorMessage)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
