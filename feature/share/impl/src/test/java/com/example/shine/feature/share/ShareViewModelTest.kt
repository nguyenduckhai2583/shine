package com.example.shine.feature.share

import com.example.shine.core.model.DirectMessage
import com.example.shine.core.model.SyncStatus
import com.example.shine.core.session.SessionManager
import com.example.shine.core.session.testSessionManager
import com.example.shine.core.testing.data.testChannel
import com.example.shine.core.testing.data.testDirectMessage
import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.repository.FakeChannelRepository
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShareViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var channelRepository: FakeChannelRepository
    private lateinit var directMessageRepository: FakeDirectMessageRepository
    private lateinit var sessionScope: CoroutineScope
    private lateinit var sessionManager: SessionManager

    private val testUris = listOf("content://media/external/images/1")

    @Before
    fun setUp() {
        channelRepository = FakeChannelRepository()
        directMessageRepository = FakeDirectMessageRepository()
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

    private fun createViewModel(imageUris: List<String> = testUris) = ShareViewModel(
        imageUris = imageUris,
        channelRepository = channelRepository,
        directMessageRepository = directMessageRepository,
        sessionManager = sessionManager,
    )

    @Test
    fun localTargetsPresent_onInit_observesLocalFlowsWithoutRemoteRefresh() = runTest {
        val uris = listOf("content://img/1", "content://img/2")
        channelRepository.sendChannels(listOf(testChannel(id = "c1", name = "general", lastActivityAt = 100L)))
        directMessageRepository.sendDirectMessages(
            listOf(
                testDirectMessage(id = "d1", name = "Alice", lastActivityAt = 200L),
                DirectMessage(id = "d2", name = "Bob", createdAt = 150L, lastActivityAt = null),
            ),
        )

        val viewModel = createViewModel(uris)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals(uris, state.imageUris)
        assertFalse(state.isLoading)
        assertEquals("", state.searchQuery)
        assertEquals(0, channelRepository.getChannelsCallCount)
        assertEquals(0, directMessageRepository.getDmsCallCount)
        assertEquals(listOf("Alice", "Bob", "general"), state.targets.map { it.name })
    }

    @Test
    fun moreThanTenTargets_withEmptyQuery_sortsByRecencyAndCapsAtTen() = runTest {
        val channels = (1..7).map { index ->
            testChannel(
                id = "c$index",
                name = "channel-$index",
                lastActivityAt = index * 10L,
            )
        }
        val dms = (1..7).map { index ->
            testDirectMessage(
                id = "d$index",
                name = "dm-$index",
                lastActivityAt = index * 10L + 5L,
            )
        }
        channelRepository.sendChannels(channels)
        directMessageRepository.sendDirectMessages(dms)

        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals(ShareConstants.MAX_RECENT_TARGETS, state.targets.size)
        assertEquals(
            listOf("dm-7", "channel-7", "dm-6", "channel-6", "dm-5", "channel-5", "dm-4", "channel-4", "dm-3", "channel-3"),
            state.targets.map { it.name },
        )
    }

    @Test
    fun errorChannel_whenObserved_isExcludedFromTargets() = runTest {
        channelRepository.sendChannels(
            listOf(
                testChannel(id = "c-ok", name = "valid-channel", syncStatus = SyncStatus.SYNCED, lastActivityAt = 100L),
                testChannel(id = "c-err", name = "failed-channel", syncStatus = SyncStatus.ERROR, lastActivityAt = 999L),
            ),
        )

        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(listOf("valid-channel"), viewModel.uiState.value.targets.map { it.name })
    }

    @Test
    fun searchQuery_matchesAllTargetsBeyondTopTen_andBlankQueryRestoresTopTen() = runTest {
        val channels = (1..12).map { index ->
            testChannel(
                id = "c$index",
                name = if (index == 1) "archive-oldest" else "channel-$index",
                lastActivityAt = index * 10L,
            )
        }
        val dms = listOf(
            testDirectMessage(id = "d1", name = "Archive Bot", lastActivityAt = 5L),
        )
        channelRepository.sendChannels(channels)
        directMessageRepository.sendDirectMessages(dms)

        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val initial = viewModel.uiState.value
        assertEquals(10, initial.targets.size)
        assertFalse(initial.targets.any { it.name == "archive-oldest" })
        assertFalse(initial.targets.any { it.name == "Archive Bot" })

        viewModel.onSearchQueryChange("  ARCHIVE ")
        val searched = viewModel.uiState.value
        assertEquals("  ARCHIVE ", searched.searchQuery)
        assertEquals(listOf("archive-oldest", "Archive Bot"), searched.targets.map { it.name })

        viewModel.onSearchQueryChange("   ")
        val restored = viewModel.uiState.value
        assertEquals("   ", restored.searchQuery)
        assertEquals(10, restored.targets.size)
    }
}
