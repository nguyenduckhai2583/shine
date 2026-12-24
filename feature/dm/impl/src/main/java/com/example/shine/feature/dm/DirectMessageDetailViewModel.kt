package com.example.shine.feature.dm

import androidx.lifecycle.viewModelScope
import com.example.shine.core.common.R
import com.example.shine.core.common.base.BaseViewModel
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.data.repository.DirectMessageRepository
import com.example.shine.core.model.DirectMessage
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.feature.shortcut.api.AppShortcutManager
import com.example.shine.feature.shortcut.api.PublishedConversationShortcut
import com.example.shine.feature.shortcut.api.ShareShortcutTarget
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DirectMessageDetailUiState {
    data object Loading : DirectMessageDetailUiState
    data class Success(
        val directMessage: DirectMessage,
        val messageId: String? = null,
        val shareImageUris: List<String> = emptyList(),
    ) : DirectMessageDetailUiState
    data class Error(val message: UiText = UiText.Resource(R.string.error_unknown)) : DirectMessageDetailUiState
}

data class OpenBubbleEvent(
    val directMessage: DirectMessage,
    val shortcut: PublishedConversationShortcut,
    val deepLinkHost: String,
    val messageId: String? = null,
)

@HiltViewModel(assistedFactory = DirectMessageDetailViewModel.Factory::class)
class DirectMessageDetailViewModel @AssistedInject constructor(
    @Assisted("dmId") private val dmId: String,
    @Assisted("messageId") private val messageId: String? = null,
    @Assisted private val shareImageUris: List<String> = emptyList(),
    private val directMessageRepository: DirectMessageRepository,
    private val appShortcutManager: AppShortcutManager,
    private val deepLinkConfig: DeepLinkConfig,
) : BaseViewModel() {

    private val _bubbleEvents = Channel<OpenBubbleEvent>(Channel.BUFFERED)
    val bubbleEvents: Flow<OpenBubbleEvent> = _bubbleEvents.receiveAsFlow()

    private var bubbleJob: Job? = null

    val uiState: StateFlow<DirectMessageDetailUiState> = directMessageRepository
        .getDirectMessageFlow(dmId)
        .map { dm ->
            if (dm != null) {
                DirectMessageDetailUiState.Success(
                    directMessage = dm,
                    messageId = messageId,
                    shareImageUris = shareImageUris,
                )
            } else {
                DirectMessageDetailUiState.Error()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DirectMessageDetailUiState.Loading,
        )

    init {
        load()
    }

    fun load() {
        execute(task = { directMessageRepository.getDirectMessage(dmId) })
    }

    fun popOutAsBubble() {
        if (bubbleJob?.isActive == true) return
        val (dm, activeMessageId) = (uiState.value as? DirectMessageDetailUiState.Success) ?: return
        bubbleJob = viewModelScope.launch {
            val shortcut = try {
                appShortcutManager.ensureConversationShortcut(
                    ShareShortcutTarget(
                        id = dm.id,
                        name = dm.name,
                        type = dm.type,
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                return@launch
            }
            _bubbleEvents.send(
                OpenBubbleEvent(
                    directMessage = dm,
                    shortcut = shortcut,
                    deepLinkHost = deepLinkConfig.host,
                    messageId = activeMessageId,
                ),
            )
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(
            @Assisted("dmId") dmId: String,
            @Assisted("messageId") messageId: String? = null,
            shareImageUris: List<String> = emptyList(),
        ): DirectMessageDetailViewModel
    }
}
