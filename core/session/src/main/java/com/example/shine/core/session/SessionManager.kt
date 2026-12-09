package com.example.shine.core.session

import com.example.shine.core.common.di.ApplicationScope
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.model.AuthState
import com.example.shine.core.model.Session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for in-memory session, current workspace, and application authentication state.
 * Observes [SessionLocalDataSource] and exposes reactive state flows and suspending getters backed by the in-memory cache.
 */
@Singleton
class SessionManager @Inject constructor(
    sessionLocalDataSource: SessionLocalDataSource,
    @ApplicationScope scope: CoroutineScope,
) {
    private val cache: StateFlow<SessionCache> = sessionLocalDataSource.session
        .map<Session?, SessionCache> { SessionCache.Loaded(it) }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = SessionCache.Loading,
        )

    val session: Flow<Session?> = cache
        .filterIsInstance<SessionCache.Loaded>()
        .map { it.session }
        .distinctUntilChanged()

    val workspaceId: Flow<String?> = cache
        .filterIsInstance<SessionCache.Loaded>()
        .map { it.session?.workspaceId }
        .distinctUntilChanged()

    val authState: StateFlow<AuthState> = cache
        .map { state ->
            when (state) {
                SessionCache.Loading -> AuthState.Initializing
                is SessionCache.Loaded -> when {
                    state.session == null -> AuthState.Unauthenticated
                    state.session.workspaceId.isNullOrEmpty() -> AuthState.SelectWorkspace
                    else -> AuthState.Authenticated
                }
            }
        }
        .distinctUntilChanged()
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = AuthState.Initializing,
        )

    suspend fun getSession(): Session? =
        (cache.first { it is SessionCache.Loaded } as SessionCache.Loaded).session

    suspend fun currentToken(): String? = getSession()?.token

    suspend fun currentWorkspaceId(): String? = getSession()?.workspaceId

    suspend fun currentUserId(): String? = getSession()?.user?.id

    private sealed interface SessionCache {
        data object Loading : SessionCache
        data class Loaded(val session: Session?) : SessionCache
    }
}
