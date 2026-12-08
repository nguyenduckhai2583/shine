package com.example.shine.feature.channel

import app.cash.turbine.test
import com.example.shine.core.session.SessionManager
import com.example.shine.core.session.testSessionManager
import com.example.shine.core.testing.data.testChannel
import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.repository.FakeChannelRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.core.testing.util.FakeAppShortcutManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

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
    fun load_success_showsChannelAndUpdatesShortcut() = runTest {
        repository.sendChannels(listOf(CHANNEL))

        val viewModel = ChannelDetailViewModel(
            channelId = "1",
            channelRepository = repository,
            sessionManager = sessionManager,
            shortcutManager = shortcutManager,
        )
        viewModel.uiState.test {
            assertEquals(ChannelDetailUiState.Success(CHANNEL), awaitItem())
            assertEquals("1", shortcutManager.lastUpdatedChannelId)
            assertEquals("general", shortcutManager.lastUpdatedChannelName)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun load_withShareImageUris_exposesShareImageUrisInSuccessState() = runTest {
        repository.sendChannels(listOf(CHANNEL))
        val sharedUris = listOf("content://media/external/images/1")

        val viewModel = ChannelDetailViewModel(
            channelId = "1",
            shareImageUris = sharedUris,
            channelRepository = repository,
            sessionManager = sessionManager,
            shortcutManager = shortcutManager,
        )
        viewModel.uiState.test {
            assertEquals(ChannelDetailUiState.Success(CHANNEL, sharedUris), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun channelNull_showsErrorUntilFetched() = runTest {
        val viewModel = ChannelDetailViewModel(
            channelId = "1",
            channelRepository = repository,
            sessionManager = sessionManager,
            shortcutManager = shortcutManager,
        )
        viewModel.uiState.test {
            assertEquals(ChannelDetailUiState.Error(), awaitItem())
            assertNull(shortcutManager.lastUpdatedChannelId)

            repository.sendChannels(listOf(CHANNEL))

            assertEquals(ChannelDetailUiState.Success(CHANNEL), awaitItem())
            assertEquals("1", shortcutManager.lastUpdatedChannelId)
            assertEquals("general", shortcutManager.lastUpdatedChannelName)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun offlineFirst_withCachedData_stillShowsChannel() = runTest {
        repository.sendChannels(listOf(CHANNEL))
        repository.nextError = RuntimeException("Offline")

        val viewModel = ChannelDetailViewModel(
            channelId = "1",
            channelRepository = repository,
            sessionManager = sessionManager,
            shortcutManager = shortcutManager,
        )
        viewModel.uiState.test {
            assertEquals(ChannelDetailUiState.Success(CHANNEL), awaitItem())
            assertEquals("1", shortcutManager.lastUpdatedChannelId)
            cancelAndIgnoreRemainingEvents()
        }
    }

    companion object {
        private val CHANNEL = testChannel(id = "1", name = "general")
    }
}
