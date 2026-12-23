package com.example.shine.feature.channel

import com.example.shine.core.session.SessionManager
import com.example.shine.core.session.testSessionManager
import com.example.shine.core.testing.data.testChannel
import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.repository.FakeChannelRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.feature.shortcut.api.FakeAppShortcutManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChannelDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeChannelRepository()
    private val shortcutManager = FakeAppShortcutManager()
    private lateinit var sessionScope: CoroutineScope
    private lateinit var sessionManager: SessionManager

    @Before
    fun setUp() {
        sessionScope = CoroutineScope(mainDispatcherRule.testDispatcher)
        sessionManager = testSessionManager(
            scope = sessionScope,
            initialSession = testSession(workspaceId = "ws-1"),
        )
    }

    @After
    fun tearDown() {
        sessionScope.cancel()
    }

    @Test
    fun channelExists_whenLoaded_showsSuccessAndUpdatesShortcut() = runTest {
        repository.sendChannels(listOf(CHANNEL))

        val viewModel = ChannelDetailViewModel(
            channelId = "1",
            channelRepository = repository,
            sessionManager = sessionManager,
            shortcutManager = shortcutManager,
        )
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(ChannelDetailUiState.Success(CHANNEL), viewModel.uiState.value)
        assertEquals("1", shortcutManager.lastUpdatedChannelId)
        assertEquals("general", shortcutManager.lastUpdatedChannelName)
        assertEquals(listOf("1"), repository.recentChannelIdsFlow("ws-1").first())
    }

    @Test
    fun channelExists_withMessageId_exposesMessageIdInSuccessState() = runTest {
        repository.sendChannels(listOf(CHANNEL))

        val viewModel = ChannelDetailViewModel(
            channelId = "1",
            messageId = "msg-999",
            channelRepository = repository,
            sessionManager = sessionManager,
            shortcutManager = shortcutManager,
        )
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(
            ChannelDetailUiState.Success(channel = CHANNEL, messageId = "msg-999"),
            viewModel.uiState.value,
        )
    }

    @Test
    fun channelExists_withShareImageUris_exposesShareImageUrisInSuccessState() = runTest {
        repository.sendChannels(listOf(CHANNEL))
        val sharedUris = listOf("content://media/external/images/1")

        val viewModel = ChannelDetailViewModel(
            channelId = "1",
            shareImageUris = sharedUris,
            channelRepository = repository,
            sessionManager = sessionManager,
            shortcutManager = shortcutManager,
        )
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(
            ChannelDetailUiState.Success(channel = CHANNEL, shareImageUris = sharedUris),
            viewModel.uiState.value,
        )
    }

    @Test
    fun channelMissingInitially_whenEmittedLater_transitionsFromErrorToSuccess() = runTest {
        val viewModel = ChannelDetailViewModel(
            channelId = "1",
            channelRepository = repository,
            sessionManager = sessionManager,
            shortcutManager = shortcutManager,
        )
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(ChannelDetailUiState.Error(), viewModel.uiState.value)
        assertNull(shortcutManager.lastUpdatedChannelId)

        repository.sendChannels(listOf(CHANNEL))

        assertEquals(ChannelDetailUiState.Success(CHANNEL), viewModel.uiState.value)
        assertEquals("1", shortcutManager.lastUpdatedChannelId)
        assertEquals("general", shortcutManager.lastUpdatedChannelName)
    }

    @Test
    fun cachedChannelAvailable_whenRemoteFails_stillShowsChannel() = runTest {
        repository.sendChannels(listOf(CHANNEL))
        repository.nextError = RuntimeException("Offline")

        val viewModel = ChannelDetailViewModel(
            channelId = "1",
            channelRepository = repository,
            sessionManager = sessionManager,
            shortcutManager = shortcutManager,
        )
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(ChannelDetailUiState.Success(CHANNEL), viewModel.uiState.value)
        assertEquals("1", shortcutManager.lastUpdatedChannelId)
    }

    companion object {
        private val CHANNEL = testChannel(id = "1", name = "general")
    }
}
