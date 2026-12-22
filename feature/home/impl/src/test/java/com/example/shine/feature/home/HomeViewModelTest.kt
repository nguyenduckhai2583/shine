package com.example.shine.feature.home

import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.data.testWorkspace
import com.example.shine.core.testing.domain.FakeSignOutUseCase
import com.example.shine.core.testing.repository.FakeAuthRepository
import com.example.shine.core.testing.repository.FakeUserRepository
import com.example.shine.core.testing.repository.FakeWorkspaceRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.feature.shortcut.api.FakeAppShortcutManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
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
    private val signOutUseCase = FakeSignOutUseCase()

    @Before
    fun setUp() {
        workspaceRepository.onSelectWorkspace = { workspaceId ->
            authRepository.setSession(
                authRepository.session.value?.copy(workspaceId = workspaceId),
            )
        }
    }

    @Test
    fun signedInUser_onInit_exposesProfileAndWorkspaces() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals("ws-1", state.selectedWorkspaceId)
        assertEquals("Default Workspace", state.currentWorkspaceName)
        assertEquals("https://example.com/avatar.jpg", state.avatarUrl)
        assertEquals("Jane Doe", state.displayName)
        assertEquals("jane@example.com", state.userEmail)
        assertEquals(2, state.workspaces.size)
    }

    @Test
    fun workspaceSelected_whenDifferentWorkspace_updatesWorkspaceAndClearsShortcuts() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.selectWorkspace("ws-2")

        assertEquals("ws-2", workspaceRepository.selectedWorkspaceId.value)
        assertEquals("ws-2", viewModel.uiState.value.selectedWorkspaceId)
        assertEquals(1, userRepository.getChatUsersCalls)
        assertEquals("ws-2", userRepository.lastWorkspaceId)
        assertEquals(1, shortcutManager.removeRecentCalls)
        assertEquals(1, shortcutManager.removeShareCalls)
    }

    @Test
    fun workspaceSwitch_duringPreload_fetchesChatUsersBeforeSwitching() = runTest {
        var chatUsersCalled = false
        var selectedIdDuringPreload: String? = null
        userRepository.onGetChatUsers = {
            chatUsersCalled = true
            selectedIdDuringPreload = workspaceRepository.selectedWorkspaceId.value
        }

        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.selectWorkspace("ws-2")

        assertTrue(chatUsersCalled)
        assertEquals("ws-1", selectedIdDuringPreload)
        assertEquals("ws-2", workspaceRepository.selectedWorkspaceId.value)
    }

    @Test
    fun signOut_whenInvoked_clearsShortcutsAndSignsOut() = runTest {
        val viewModel = createViewModel()

        viewModel.signOut()

        assertTrue(signOutUseCase.isSignedOut)
        assertEquals(1, shortcutManager.removeAllCalls)
    }

    private fun createViewModel() = HomeViewModel(
        authRepository = authRepository,
        workspaceRepository = workspaceRepository,
        userRepository = userRepository,
        shortcutManager = shortcutManager,
        signOutUseCase = signOutUseCase,
    )
}
