package com.example.shine.ui.navigation

import android.content.Intent
import androidx.lifecycle.viewModelScope
import com.example.shine.core.common.base.BaseViewModel
import com.example.shine.core.common.network.NetworkMonitor
import com.example.shine.core.session.SessionManager
import com.example.shine.core.session.SessionPreloader
import com.example.shine.core.model.AuthState
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val sessionPreloader: SessionPreloader,
    private val deepLinkHandler: AppDeepLinkHandler,
    networkMonitor: NetworkMonitor,
    val entryProviderInstallers: Set<@JvmSuppressWildcards EntryProviderInstaller>,
) : BaseViewModel() {

    val authState: StateFlow<AuthState> = sessionManager.authState

    val isOffline: StateFlow<Boolean> = networkMonitor.isOnline
        .map { !it }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    private val _deepLinkResult = MutableStateFlow<DeepLinkResult?>(null)
    val deepLinkResult: StateFlow<DeepLinkResult?> = _deepLinkResult.asStateFlow()

    init {
        viewModelScope.launch {
            authState.collect { state ->
                when (state) {
                    AuthState.Authenticated -> {
                        sessionManager.currentWorkspaceId()?.let { workspaceId ->
                            sessionPreloader.preloadIfNeeded(workspaceId)
                        }
                    }
                    AuthState.Unauthenticated -> sessionPreloader.reset()
                    AuthState.SelectWorkspace,
                    AuthState.Initializing -> Unit
                }
            }
        }
    }

    fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val result = deepLinkHandler.handleIntent(intent)
        if (result != null) {
            _deepLinkResult.value = result
        }
    }

    fun onDeepLinkConsumed() {
        _deepLinkResult.value = null
    }
}
