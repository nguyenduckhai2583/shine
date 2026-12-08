package com.example.shine.feature.dm

import app.cash.turbine.test
import com.example.shine.core.common.R
import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.session.SessionManager
import com.example.shine.core.session.testSessionManager
import com.example.shine.core.testing.data.testDirectMessage
import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.repository.FakeDirectMessageRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DmsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val initialDms = listOf(testDirectMessage(id = "1", name = "Alice", lastActivityAt = 1000L))
    private lateinit var dmRepository: FakeDirectMessageRepository
    private lateinit var sessionScope: CoroutineScope
    private lateinit var sessionManager: SessionManager

    @Before
    fun setUp() {
        dmRepository = FakeDirectMessageRepository(initialDms)
        sessionScope = CoroutineScope(mainDispatcherRule.testDispatcher)
        sessionManager = testSessionManager(
            scope = sessionScope,
            initialSession = testSession(token = "tok", workspaceId = "ws-1"),
        )
    }

    @After
    fun tearDown() {
        sessionScope.cancel()
    }

    @Test
    fun uiState_initiallyIsLoading() {
        val viewModel = DmsViewModel(dmRepository, sessionManager)
        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun dmsInitiallyEmpty_whenNotCollected_keepsLoadingTrue() {
        dmRepository.sendDirectMessages(emptyList())
        val viewModel = DmsViewModel(dmRepository, sessionManager)

        assertTrue(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.dms.isEmpty())
    }

    @Test
    fun activeWorkspace_onInit_observesDmsAndLoadsRemote() = runTest {
        val viewModel = DmsViewModel(dmRepository, sessionManager)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals(1, state.dms.size)
        assertEquals("Alice", state.dms.first().name)
        assertFalse(state.isLoading)
        assertEquals(1, dmRepository.getDmsCallCount)
    }

    @Test
    fun refresh_whenSucceeds_togglesIsRefreshingAndReloadsDms() = runTest {
        val viewModel = DmsViewModel(dmRepository, sessionManager)

        viewModel.uiState.test {
            awaitItem()

            viewModel.refresh()

            assertTrue(awaitItem().isRefreshing)
            val state = awaitItem()
            assertFalse(state.isRefreshing)
            assertEquals(2, dmRepository.getDmsCallCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun refresh_whenFails_exposesUserError() = runTest {
        val viewModel = DmsViewModel(dmRepository, sessionManager)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        dmRepository.nextError = AppException(AppErrorEnum.NO_INTERNET)
        viewModel.refresh()

        val state = viewModel.uiState.value
        assertFalse(state.isRefreshing)
        assertEquals(UiText(R.string.error_no_internet), state.userError)
    }

    @Test
    fun userError_whenCleared_resetsToNull() = runTest {
        dmRepository.nextError = AppException(AppErrorEnum.NO_INTERNET)
        val viewModel = DmsViewModel(dmRepository, sessionManager)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(UiText(R.string.error_no_internet), viewModel.uiState.value.userError)

        viewModel.clearUserError()
        assertNull(viewModel.uiState.value.userError)
    }
}
