package com.example.shine.feature.conversationsettings

import com.example.shine.core.common.ui.UiText
import com.example.shine.core.testing.data.testChannel
import com.example.shine.core.testing.data.testDirectMessage
import com.example.shine.core.testing.repository.FakeChannelRepository
import com.example.shine.core.testing.repository.FakeConversationSettingRepository
import com.example.shine.core.testing.repository.FakeDirectMessageRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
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
    fun channelConversation_whenLoaded_exposesChannelInfo() = runTest {
        val viewModel = ConversationSettingsViewModel(
            conversationId = "channel-1",
            conversationType = ConversationType.CHANNEL,
            channelRepository = channelRepository,
            directMessageRepository = directMessageRepository,
            conversationSettingRepository = settingRepository,
        )
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals("general", state.title)
        assertEquals(
            UiText.Resource(R.string.conversation_settings_public_channel),
            state.subtitle,
        )
        assertEquals(ConversationType.CHANNEL, state.type)
        assertTrue(state.isNotificationEnabled)
        assertFalse(state.isLoading)
    }

    @Test
    fun dmConversation_whenLoaded_exposesDmInfo() = runTest {
        val viewModel = ConversationSettingsViewModel(
            conversationId = "dm-1",
            conversationType = ConversationType.DM,
            channelRepository = channelRepository,
            directMessageRepository = directMessageRepository,
            conversationSettingRepository = settingRepository,
        )
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals("Alice Smith", state.title)
        assertNull(state.subtitle)
        assertEquals(ConversationType.DM, state.type)
        assertTrue(state.isNotificationEnabled)
        assertFalse(state.isLoading)
    }

    @Test
    fun notificationPreference_whenToggled_updatesUiState() = runTest {
        val viewModel = ConversationSettingsViewModel(
            conversationId = "channel-1",
            conversationType = ConversationType.CHANNEL,
            channelRepository = channelRepository,
            directMessageRepository = directMessageRepository,
            conversationSettingRepository = settingRepository,
        )
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertTrue(viewModel.uiState.value.isNotificationEnabled)

        viewModel.setNotificationEnabled(false)
        assertFalse(viewModel.uiState.value.isNotificationEnabled)

        viewModel.setNotificationEnabled(true)
        assertTrue(viewModel.uiState.value.isNotificationEnabled)
    }
}
