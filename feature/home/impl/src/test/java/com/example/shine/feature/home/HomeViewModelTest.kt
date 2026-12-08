package com.example.shine.feature.home

import app.cash.turbine.test
import com.example.shine.core.domain.SignOutUseCaseImpl
import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.data.testWorkspace
import com.example.shine.core.testing.repository.FakeAuthRepository
import com.example.shine.core.testing.repository.FakeUserRepository
import com.example.shine.core.testing.repository.FakeWorkspaceRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.core.testing.util.FakeAppShortcutManager
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository(initialSession = testSession())
    private val workspaceRepository = FakeWorkspaceRepository(
        initialWorkspaces = listOf(
            testWorkspace(id = "ws-1", name = "Default Workspace", subdomain = "default"),
            testWorkspace(id = "ws-2", name = "Second Workspace", subdomain = "second"),
        ),
        initialSelectedId = "ws-1",
    )
    private val userRepository = FakeUserRepository()
    private val shortcutManager = FakeAppShortcutManager()
    private val signOutUseCase = SignOutUseCaseImpl(authRepository, mainDispatcherRule.testDispatcher)

    @Before
    fun setUp() {
        workspaceRepository.onSelectWorkspace = { workspaceId ->
            authRepository.setSession(
                authRepository.session.value?.copy(workspaceId = workspaceId),
            )
        }
    }

    @Test
    fun init_observesSessionAndWorkspaces() = runTest {
        val viewModel = HomeViewModel(authRepository, workspaceRepository, userRepository, shortcutManager, signOutUseCase)
        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("ws-1", state.selectedWorkspaceId)
            assertEquals("Default Workspace", state.currentWorkspaceName)
            assertEquals("https://example.com/avatar.jpg", state.avatarUrl)
            assertEquals("Jane Doe", state.displayName)
            assertEquals("jane@example.com", state.userEmail)
            assertEquals(2, state.workspaces.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun selectWorkspace_updatesWorkspace() = runTest {
        val viewModel = HomeViewModel(authRepository, workspaceRepository, userRepository, shortcutManager, signOutUseCase)
        viewModel.uiState.test {
            awaitItem()
            viewModel.selectWorkspace("ws-2")

            assertEquals("ws-2", workspaceRepository.selectedWorkspaceId.value)
            assertEquals(1, userRepository.getChatUsersCalls)
            assertEquals("ws-2", userRepository.lastWorkspaceId)
            assertEquals(1, shortcutManager.removeRecentCalls)
            assertEquals(1, shortcutManager.removeShareCalls)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun selectWorkspace_runsPreloadBeforeEmittingSelectedWorkspace() = runTest {
        var chatUsersCalled = false
        var selectedIdDuringPreload: String? = null
        userRepository.onGetChatUsers = {
            chatUsersCalled = true
            selectedIdDuringPreload = workspaceRepository.selectedWorkspaceId.value
        }

        val viewModel = HomeViewModel(authRepository, workspaceRepository, userRepository, shortcutManager, signOutUseCase)
        viewModel.uiState.test {
            awaitItem()
            viewModel.selectWorkspace("ws-2")

            assertTrue(chatUsersCalled)
            assertEquals("ws-1", selectedIdDuringPreload)
            assertEquals("ws-2", workspaceRepository.selectedWorkspaceId.value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun signOut_invokesAuthRepositorySignOut() = runTest {
        val viewModel = HomeViewModel(authRepository, workspaceRepository, userRepository, shortcutManager, signOutUseCase)
        viewModel.signOut()

        assertNull(authRepository.session.value)
        assertEquals(1, shortcutManager.removeAllCalls)
    }
}
