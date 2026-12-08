package com.example.shine.feature.dm

import app.cash.turbine.test
import com.example.shine.core.testing.data.testDirectMessage
import com.example.shine.core.testing.repository.FakeDirectMessageRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DirectMessageDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeDirectMessageRepository()

    @Test
    fun load_success_showsDirectMessage() = runTest {
        repository.sendDirectMessages(listOf(DM))

        val viewModel = DirectMessageDetailViewModel(
            dmId = "1",
            directMessageRepository = repository,
        )
        viewModel.uiState.test {
            assertEquals(DirectMessageDetailUiState.Success(DM), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun load_withShareImageUris_exposesShareImageUrisInSuccessState() = runTest {
        repository.sendDirectMessages(listOf(DM))
        val sharedUris = listOf("content://media/external/images/2")

        val viewModel = DirectMessageDetailViewModel(
            dmId = "1",
            shareImageUris = sharedUris,
            directMessageRepository = repository,
        )
        viewModel.uiState.test {
            assertEquals(DirectMessageDetailUiState.Success(DM, sharedUris), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun dmNull_showsErrorUntilFetched() = runTest {
        val viewModel = DirectMessageDetailViewModel(
            dmId = "1",
            directMessageRepository = repository,
        )
        viewModel.uiState.test {
            assertEquals(DirectMessageDetailUiState.Error(), awaitItem())

            repository.sendDirectMessages(listOf(DM))
            assertEquals(DirectMessageDetailUiState.Success(DM), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun offlineFirst_withCachedData_stillShowsDirectMessage() = runTest {
        repository.sendDirectMessages(listOf(DM))
        repository.nextError = RuntimeException("Offline")

        val viewModel = DirectMessageDetailViewModel(
            dmId = "1",
            directMessageRepository = repository,
        )
        viewModel.uiState.test {
            assertEquals(DirectMessageDetailUiState.Success(DM), awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    companion object {
        private val DM = testDirectMessage(id = "1", name = "Alice")
    }
}
