package com.example.shine.feature.conversationsettings

import app.cash.turbine.test
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.testing.data.testChannel
import com.example.shine.core.testing.data.testDirectMessage
import com.example.shine.core.testing.repository.FakeChannelRepository
import com.example.shine.core.testing.repository.FakeConversationSettingRepository
import com.example.shine.core.testing.repository.FakeDirectMessageRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ConversationSettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val channelRepository = FakeChannelRepository(
        initialChannels = listOf(testChannel(id = "channel-1", name = "general")),
    )
    private val directMessageRepository = FakeDirectMessageRepository(
        initialDms = listOf(testDirectMessage(id = "dm-1", name = "Alice Smith")),
    )
    private val settingRepository = FakeConversationSettingRepository()

    @Test
    fun loadChannel_success_showsChannelInfo() = runTest {
        val viewModel = ConversationSettingsViewModel(
            conversationId = "channel-1",
            conversationType = ConversationType.CHANNEL,
            channelRepository = channelRepository,
            directMessageRepository = directMessageRepository,
            conversationSettingRepository = settingRepository,
        )

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("general", state.title)
            assertEquals(
                UiText.Resource(R.string.conversation_settings_public_channel),
                state.subtitle,
            )
            assertEquals(ConversationType.CHANNEL, state.type)
            assertTrue(state.isNotificationEnabled)
            assertFalse(state.isLoading)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun loadDm_success_showsDmInfo() = runTest {
        val viewModel = ConversationSettingsViewModel(
            conversationId = "dm-1",
            conversationType = ConversationType.DM,
            channelRepository = channelRepository,
            directMessageRepository = directMessageRepository,
            conversationSettingRepository = settingRepository,
        )

        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("Alice Smith", state.title)
            assertNull(state.subtitle)
            assertEquals(ConversationType.DM, state.type)
            assertTrue(state.isNotificationEnabled)
            assertFalse(state.isLoading)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun setNotificationEnabled_updatesState() = runTest {
        val viewModel = ConversationSettingsViewModel(
            conversationId = "channel-1",
            conversationType = ConversationType.CHANNEL,
            channelRepository = channelRepository,
            directMessageRepository = directMessageRepository,
            conversationSettingRepository = settingRepository,
        )

        viewModel.uiState.test {
            assertTrue(awaitItem().isNotificationEnabled)

            viewModel.setNotificationEnabled(false)
            assertFalse(awaitItem().isNotificationEnabled)

            viewModel.setNotificationEnabled(true)
            assertTrue(awaitItem().isNotificationEnabled)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
