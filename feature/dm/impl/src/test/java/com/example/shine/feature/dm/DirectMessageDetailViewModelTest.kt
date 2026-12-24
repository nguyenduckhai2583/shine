package com.example.shine.feature.dm

import app.cash.turbine.test
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.core.testing.data.testDirectMessage
import com.example.shine.core.testing.repository.FakeDirectMessageRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.feature.shortcut.api.FakeAppShortcutManager
import com.example.shine.feature.shortcut.api.ShareShortcutTarget
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DirectMessageDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeDirectMessageRepository()
    private val shortcutManager = FakeAppShortcutManager()
    private val deepLinkConfig = DeepLinkConfig(host = "example.com")

    private fun createViewModel(
        dmId: String = "1",
        messageId: String? = null,
        shareImageUris: List<String> = emptyList(),
    ) = DirectMessageDetailViewModel(
        dmId = dmId,
        messageId = messageId,
        shareImageUris = shareImageUris,
        directMessageRepository = repository,
        appShortcutManager = shortcutManager,
        deepLinkConfig = deepLinkConfig,
    )

    @Test
    fun dmExists_whenLoaded_showsSuccess() = runTest {
        repository.sendDirectMessages(listOf(DM))

        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(DirectMessageDetailUiState.Success(DM), viewModel.uiState.value)
    }

    @Test
    fun dmExists_withMessageId_exposesMessageIdInSuccessState() = runTest {
        repository.sendDirectMessages(listOf(DM))

        val viewModel = createViewModel(messageId = "msg-555")
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(
            DirectMessageDetailUiState.Success(directMessage = DM, messageId = "msg-555"),
            viewModel.uiState.value,
        )
    }

    @Test
    fun dmExists_withShareImageUris_exposesShareImageUrisInSuccessState() = runTest {
        repository.sendDirectMessages(listOf(DM))
        val sharedUris = listOf("content://media/external/images/2")

        val viewModel = createViewModel(shareImageUris = sharedUris)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(
            DirectMessageDetailUiState.Success(directMessage = DM, shareImageUris = sharedUris),
            viewModel.uiState.value,
        )
    }

    @Test
    fun dmMissingInitially_whenEmittedLater_transitionsFromErrorToSuccess() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(DirectMessageDetailUiState.Error(), viewModel.uiState.value)

        repository.sendDirectMessages(listOf(DM))
        assertEquals(DirectMessageDetailUiState.Success(DM), viewModel.uiState.value)
    }

    @Test
    fun cachedDmAvailable_whenRemoteFails_stillShowsDirectMessage() = runTest {
        repository.sendDirectMessages(listOf(DM))
        repository.nextError = RuntimeException("Offline")

        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(DirectMessageDetailUiState.Success(DM), viewModel.uiState.value)
    }

    @Test
    fun dmLoaded_whenPopOutAsBubble_ensuresShortcutAndEmitsBubbleEvent() = runTest {
        repository.sendDirectMessages(listOf(DM))

        val viewModel = createViewModel(messageId = "msg-9")
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.bubbleEvents.test {
            viewModel.popOutAsBubble()

            val (directMessage, shortcut, deepLinkHost, messageId) = awaitItem()
            assertEquals(DM, directMessage)
            assertEquals("share_dm_1", shortcut.id)
            assertEquals("example.com", deepLinkHost)
            assertEquals("msg-9", messageId)
        }
        assertEquals(1, shortcutManager.ensureConversationCalls)
        assertEquals(
            ShareShortcutTarget(id = DM.id, name = DM.name, type = DM.type),
            shortcutManager.lastEnsuredConversationTarget,
        )
    }

    @Test
    fun dmNotLoaded_whenPopOutAsBubble_doesNotEnsureShortcutOrEmitEvent() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.bubbleEvents.test {
            viewModel.popOutAsBubble()
            expectNoEvents()
        }
        assertEquals(0, shortcutManager.ensureConversationCalls)
    }

    @Test
    fun shortcutFailure_whenPopOutAsBubble_doesNotCrashOrEmitEvent() = runTest {
        repository.sendDirectMessages(listOf(DM))
        shortcutManager.nextEnsureConversationError = IllegalStateException("Shortcut limit")

        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.bubbleEvents.test {
            viewModel.popOutAsBubble()
            expectNoEvents()
        }
        assertEquals(1, shortcutManager.ensureConversationCalls)
    }

    companion object {
        private val DM = testDirectMessage(id = "1", name = "Alice")
    }
}
