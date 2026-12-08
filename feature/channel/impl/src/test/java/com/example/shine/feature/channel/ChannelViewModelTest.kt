package com.example.shine.feature.channel

import app.cash.turbine.test
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.session.SessionManager
import com.example.shine.core.session.testSessionManager
import com.example.shine.core.testing.data.testChannel
import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.repository.FakeChannelRepository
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
class ChannelViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val channelRepository = FakeChannelRepository(
        initialChannels = listOf(testChannel(id = "1", name = "general")),
    )
    private lateinit var sessionScope: CoroutineScope
    private lateinit var sessionManager: SessionManager

    @Before
    fun setUp() {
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
        val viewModel = ChannelViewModel(channelRepository, sessionManager)
        assertTrue(viewModel.uiState.value.isLoading)
    }

    @Test
    fun activeWorkspace_onInit_observesChannelsAndLoadsRemote() = runTest {
        val viewModel = ChannelViewModel(channelRepository, sessionManager)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals(1, state.channels.size)
        assertEquals("general", state.channels.first().name)
        assertFalse(state.isLoading)
        assertEquals(1, channelRepository.getChannelsCallCount)
    }

    @Test
    fun refresh_whenSucceeds_togglesIsRefreshingAndReloadsChannels() = runTest {
        val viewModel = ChannelViewModel(channelRepository, sessionManager)
        viewModel.uiState.test {
            val initial = awaitItem()
            assertFalse(initial.isRefreshing)

            viewModel.refresh()

            assertTrue(awaitItem().isRefreshing)
            val refreshed = awaitItem()
            assertFalse(refreshed.isRefreshing)
            assertEquals(1, refreshed.channels.size)
            assertEquals(2, channelRepository.getChannelsCallCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun refresh_whenFails_exposesUserError() = runTest {
        val viewModel = ChannelViewModel(channelRepository, sessionManager)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        channelRepository.nextError = Exception("Failed to connect")
        viewModel.refresh()

        val state = viewModel.uiState.value
        assertFalse(state.isRefreshing)
        assertEquals(UiText.Raw("Failed to connect"), state.userError)
    }

    @Test
    fun userError_whenCleared_resetsToNull() = runTest {
        val viewModel = ChannelViewModel(channelRepository, sessionManager)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        channelRepository.nextError = Exception("Failed to connect")
        viewModel.refresh()
        assertEquals(UiText.Raw("Failed to connect"), viewModel.uiState.value.userError)

        viewModel.clearUserError()
        assertNull(viewModel.uiState.value.userError)
    }

    @Test
    fun channelCreated_addsChannelToUiState() = runTest {
        val viewModel = ChannelViewModel(channelRepository, sessionManager)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.createChannel("random")

        val state = viewModel.uiState.value
        assertEquals(2, state.channels.size)
        assertTrue(state.channels.any { it.name == "random" })
    }

    @Test
    fun channelDeleted_removesChannelFromUiState() = runTest {
        val viewModel = ChannelViewModel(channelRepository, sessionManager)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.deleteChannel("1")

        assertEquals(0, viewModel.uiState.value.channels.size)
    }
}
