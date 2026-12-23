package com.example.shine.feature.channel

import androidx.lifecycle.viewModelScope
import com.example.shine.core.common.R
import com.example.shine.core.common.base.BaseViewModel
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.data.repository.ChannelRepository
import com.example.shine.core.model.Channel
import com.example.shine.core.session.SessionManager
import com.example.shine.feature.shortcut.api.AppShortcutManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ChannelDetailUiState {
    data object Loading : ChannelDetailUiState
    data class Success(
        val channel: Channel,
        val messageId: String? = null,
        val shareImageUris: List<String> = emptyList(),
    ) : ChannelDetailUiState
    data class Error(val message: UiText = UiText.Resource(R.string.error_unknown)) : ChannelDetailUiState
}

@HiltViewModel(assistedFactory = ChannelDetailViewModel.Factory::class)
class ChannelDetailViewModel @AssistedInject constructor(
    @Assisted("channelId") private val channelId: String,
    @Assisted("messageId") private val messageId: String? = null,
    @Assisted private val shareImageUris: List<String> = emptyList(),
    private val channelRepository: ChannelRepository,
    private val sessionManager: SessionManager,
    private val shortcutManager: AppShortcutManager,
) : BaseViewModel() {

    val uiState: StateFlow<ChannelDetailUiState> = channelRepository
        .getChannelFlow(channelId)
        .map { channel ->
            if (channel != null) {
                ChannelDetailUiState.Success(
                    channel = channel,
                    messageId = messageId,
                    shareImageUris = shareImageUris,
                )
            } else {
                ChannelDetailUiState.Error()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ChannelDetailUiState.Loading,
        )

    init {
        recordChannelOpened()
        load()
    }

    private fun recordChannelOpened() {
        viewModelScope.launch {
            val channel = channelRepository.getChannelFlow(channelId).filterNotNull().first()
            shortcutManager.updateRecentChannelShortcut(channel.id, channel.name)
            sessionManager.currentWorkspaceId()?.let { workspaceId ->
                channelRepository.recordRecentChannel(workspaceId, channel.id)
            }
        }
    }

    fun load() {
        execute(
            task = {
                val workspaceId = sessionManager.currentWorkspaceId().orEmpty()
                channelRepository.getChannel(channelId, workspaceId)
            },
        )
    }

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("channelId") channelId: String,
            @Assisted("messageId") messageId: String? = null,
            shareImageUris: List<String> = emptyList(),
        ): ChannelDetailViewModel
    }
}
