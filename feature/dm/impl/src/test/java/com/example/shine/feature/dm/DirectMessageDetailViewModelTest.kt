package com.example.shine.feature.dm

import com.example.shine.core.testing.data.testDirectMessage
import com.example.shine.core.testing.repository.FakeDirectMessageRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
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

    @Test
    fun dmExists_whenLoaded_showsSuccess() = runTest {
        repository.sendDirectMessages(listOf(DM))

        val viewModel = DirectMessageDetailViewModel(
            dmId = "1",
            directMessageRepository = repository,
        )
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(DirectMessageDetailUiState.Success(DM), viewModel.uiState.value)
    }

    @Test
    fun dmExists_withMessageId_exposesMessageIdInSuccessState() = runTest {
        repository.sendDirectMessages(listOf(DM))

        val viewModel = DirectMessageDetailViewModel(
            dmId = "1",
            messageId = "msg-555",
            directMessageRepository = repository,
        )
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

        val viewModel = DirectMessageDetailViewModel(
            dmId = "1",
            shareImageUris = sharedUris,
            directMessageRepository = repository,
        )
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(
            DirectMessageDetailUiState.Success(directMessage = DM, shareImageUris = sharedUris),
            viewModel.uiState.value,
        )
    }

    @Test
    fun dmMissingInitially_whenEmittedLater_transitionsFromErrorToSuccess() = runTest {
        val viewModel = DirectMessageDetailViewModel(
            dmId = "1",
            directMessageRepository = repository,
        )
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(DirectMessageDetailUiState.Error(), viewModel.uiState.value)

        repository.sendDirectMessages(listOf(DM))
        assertEquals(DirectMessageDetailUiState.Success(DM), viewModel.uiState.value)
    }

    @Test
    fun cachedDmAvailable_whenRemoteFails_stillShowsDirectMessage() = runTest {
        repository.sendDirectMessages(listOf(DM))
        repository.nextError = RuntimeException("Offline")

        val viewModel = DirectMessageDetailViewModel(
            dmId = "1",
            directMessageRepository = repository,
        )
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(DirectMessageDetailUiState.Success(DM), viewModel.uiState.value)
    }

    companion object {
        private val DM = testDirectMessage(id = "1", name = "Alice")
    }
}
