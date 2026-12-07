package com.example.shine.feature.share

import androidx.lifecycle.viewModelScope
import com.example.shine.core.common.base.BaseViewModel
import com.example.shine.core.data.repository.ChannelRepository
import com.example.shine.core.data.repository.DirectMessageRepository
import com.example.shine.core.datastore.SessionManager
import com.example.shine.core.model.SyncStatus
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

@HiltViewModel(assistedFactory = ShareViewModel.Factory::class)
class ShareViewModel @AssistedInject constructor(
    @Assisted private val imageUris: List<String>,
    private val channelRepository: ChannelRepository,
    private val directMessageRepository: DirectMessageRepository,
    sessionManager: SessionManager,
) : BaseViewModel() {

    private val _searchQuery = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ShareUiState> = sessionManager.workspaceId
        .filterNotNull()
        .distinctUntilChanged()
        .flatMapLatest { workspaceId ->
            combine(
                channelRepository.getChannelsFlow(workspaceId),
                directMessageRepository.getDirectMessagesFlow(),
                _searchQuery,
            ) { channels, dms, query ->
                val channelTargets = channels
                    .filter { it.syncStatus != SyncStatus.ERROR }
                    .map { channel ->
                        ShareTarget.ChannelTarget(
                            channel = channel,
                            recencySeconds = channel.lastActivityAt ?: channel.createdAt ?: 0L,
                        )
                    }
                val dmTargets = dms.map { dm ->
                    ShareTarget.DmTarget(
                        directMessage = dm,
                        recencySeconds = dm.time ?: dm.lastActivityAt ?: dm.createdAt ?: 0L,
                    )
                }

                val merged = (channelTargets + dmTargets).sortedWith(
                    compareByDescending<ShareTarget> { it.recencySeconds }
                        .thenBy { it.name.lowercase() },
                )

                val trimmedQuery = query.trim()
                val visibleTargets = if (trimmedQuery.isNotEmpty()) {
                    merged.filter { it.name.contains(trimmedQuery, ignoreCase = true) }
                } else {
                    merged.take(ShareConstants.MAX_RECENT_TARGETS)
                }

                ShareUiState(
                    imageUris = imageUris,
                    searchQuery = query,
                    targets = visibleTargets,
                    isLoading = false,
                )
            }
        }
        .conflate()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ShareUiState(
                imageUris = imageUris,
                isLoading = true,
            ),
        )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onTargetClick(target: ShareTarget) {
        // Placeholder for future send-image-to-conversation implementation.
    }

    @AssistedFactory
    interface Factory {
        fun create(imageUris: List<String>): ShareViewModel
    }
}
