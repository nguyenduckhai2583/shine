package com.example.shine.feature.profile

import android.net.Uri
import app.cash.turbine.test
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.repository.FakeAuthRepository
import com.example.shine.core.testing.repository.FakeUserRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository(initialSession = testSession())
    private val userRepository = FakeUserRepository()

    @Test
    fun signedInUser_onInit_exposesDisplayNameAndAvatar() = runTest {
        val viewModel = ProfileViewModel(authRepository, userRepository)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals("Jane Doe", state.name)
        assertEquals("https://example.com/avatar.jpg", state.avatarUrl)
        assertFalse(state.isLoading)
        assertEquals(UploadState.Idle, state.uploadState)
    }

    @Test
    fun avatarSelected_whenUploadSucceeds_transitionsUploadingToIdle() = runTest {
        val viewModel = ProfileViewModel(authRepository, userRepository)
        viewModel.uiState.test {
            awaitItem()
            val uri = mock(Uri::class.java)
            viewModel.onAvatarSelected(uri)

            assertEquals(UploadState.Uploading(uri), awaitItem().uploadState)
            assertEquals(UploadState.Idle, awaitItem().uploadState)
            assertEquals(uri, userRepository.lastUpdatedUri)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun avatarSelected_whenUploadFails_setsErrorUntilCleared() = runTest {
        userRepository.nextError = RuntimeException("Network upload failed")
        val viewModel = ProfileViewModel(authRepository, userRepository)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val uri = mock(Uri::class.java)
        viewModel.onAvatarSelected(uri)

        assertEquals(
            UploadState.Error(UiText.Raw("Network upload failed")),
            viewModel.uiState.value.uploadState,
        )

        viewModel.clearErrorMessage()
        assertEquals(UploadState.Idle, viewModel.uiState.value.uploadState)
    }
}
