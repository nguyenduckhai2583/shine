package com.example.shine.feature.channel

import androidx.lifecycle.viewModelScope
import com.example.shine.core.common.base.BaseViewModel
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.data.repository.ChannelRepository
import com.example.shine.core.model.Channel
import com.example.shine.core.model.SyncStatus
import com.example.shine.core.session.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChannelUiState(
    val workspaceId: String? = null,
    val channels: List<Channel> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val userError: UiText? = null,
)

data class ChannelSearchUiState(
    val workspaceId: String? = null,
    val query: String = "",
    val recentChannels: List<Channel> = emptyList(),
    val searchResults: List<Channel> = emptyList(),
)

@HiltViewModel
class ChannelViewModel @Inject constructor(
    private val channelRepository: ChannelRepository,
    private val sessionManager: SessionManager,
) : BaseViewModel() {

    private val syncedWorkspaceId = MutableStateFlow<String?>(null)
    private val isLoading = MutableStateFlow(true)
    private val isRefreshing = MutableStateFlow(false)
    private val userError = MutableStateFlow<UiText?>(null)
    private val searchQuery = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ChannelUiState> = sessionManager.workspaceId
        .filterNotNull()
        .flatMapLatest { workspaceId ->
            combine(
                channelRepository.getChannelsFlow(workspaceId),
                isLoading,
                isRefreshing,
                syncedWorkspaceId,
                userError,
            ) { channels, loading, refreshing, syncedWsId, error ->
                val isWorkspaceLoading = syncedWsId != workspaceId
                ChannelUiState(
                    workspaceId = workspaceId,
                    channels = if (isWorkspaceLoading) emptyList() else channels,
                    isLoading = isWorkspaceLoading || (loading && channels.isEmpty()),
                    isRefreshing = refreshing,
                    userError = error,
                )
            }.onStart {
                emit(
                    ChannelUiState(
                        workspaceId = workspaceId,
                        isLoading = true,
                        channels = emptyList(),
                    ),
                )
            }
        }
        .conflate()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ChannelUiState(isLoading = true),
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val searchUiState: StateFlow<ChannelSearchUiState> = uiState
        .mapNotNull { it.workspaceId }
        .distinctUntilChanged()
        .flatMapLatest { workspaceId ->
            combine(
                uiState.map { it.channels }.distinctUntilChanged(),
                channelRepository.recentChannelIdsFlow(workspaceId),
                searchQuery,
            ) { channels, recentIds, query ->
                val syncedChannels = channels.filter { it.syncStatus == SyncStatus.SYNCED }
                val syncedById = syncedChannels.associateBy { it.id }
                val trimmed = query.trim()

                ChannelSearchUiState(
                    workspaceId = workspaceId,
                    query = query,
                    recentChannels = recentIds.mapNotNull(syncedById::get),
                    searchResults = if (trimmed.isEmpty()) {
                        emptyList()
                    } else {
                        syncedChannels.filter { channel ->
                            channel.name.contains(trimmed, ignoreCase = true) ||
                                (channel.categoryName?.contains(trimmed, ignoreCase = true) == true)
                        }
                    },
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ChannelSearchUiState(),
        )

    private var currentWorkspaceId: String? = null

    init {
        viewModelScope.launch {
            sessionManager.workspaceId
                .filterNotNull()
                .distinctUntilChanged()
                .collectLatest { workspaceId ->
                    currentWorkspaceId = workspaceId
                    searchQuery.value = ""
                    loadChannels(isRefresh = false)
                }
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun refresh() {
        loadChannels(isRefresh = true)
    }

    fun clearUserError() {
        userError.value = null
    }

    fun clearError() {
        clearUserError()
    }

    fun createChannel(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val workspaceId = currentWorkspaceId ?: return
        execute(
            task = { channelRepository.createChannel(trimmed, workspaceId) },
            onError = { userError.value = it },
        )
    }

    fun deleteChannel(channelId: String) {
        execute(
            task = { channelRepository.deleteChannel(channelId) },
            onError = { userError.value = it },
        )
    }

    fun deleteFailedChannel(channelId: String) {
        deleteChannel(channelId)
    }

    private fun loadChannels(isRefresh: Boolean) {
        val workspaceId = currentWorkspaceId ?: return

        if (isRefresh) {
            isRefreshing.value = true
        } else {
            isLoading.value = true
        }

        execute(
            task = { channelRepository.getChannels(workspaceId) },
            onError = { userError.value = it },
            onComplete = {
                syncedWorkspaceId.value = workspaceId
                isLoading.value = false
                isRefreshing.value = false
            },
        )
    }
}
