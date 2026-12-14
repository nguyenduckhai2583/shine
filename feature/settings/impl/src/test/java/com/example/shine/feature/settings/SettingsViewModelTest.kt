package com.example.shine.feature.settings

import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.domain.FakeSignOutUseCase
import com.example.shine.core.testing.repository.FakeAuthRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.core.testing.util.FakeAppShortcutManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository(initialSession = testSession())
    private val shortcutManager = FakeAppShortcutManager()
    private val signOutUseCase = FakeSignOutUseCase()

    @Test
    fun signedInUser_onInit_exposesProfileDetails() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals("https://example.com/avatar.jpg", state.avatarUrl)
        assertEquals("Jane Doe", state.displayName)
        assertEquals("jane@example.com", state.userEmail)
    }

    @Test
    fun signOut_whenInvoked_clearsShortcutsAndSignsOut() = runTest {
        val viewModel = createViewModel()

        viewModel.signOut()

        assertTrue(signOutUseCase.isSignedOut)
        assertEquals(1, shortcutManager.removeAllCalls)
    }

    private fun createViewModel() = SettingsViewModel(
        authRepository = authRepository,
        shortcutManager = shortcutManager,
        signOutUseCase = signOutUseCase,
    )
}
