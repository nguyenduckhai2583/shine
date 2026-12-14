package com.example.shine.feature.settings

import androidx.lifecycle.viewModelScope
import com.example.shine.core.common.base.BaseViewModel
import com.example.shine.core.data.repository.AuthRepository
import com.example.shine.core.domain.SignOutUseCase
import com.example.shine.feature.shortcut.api.AppShortcutManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val displayName: String = "",
    val userEmail: String = "",
    val avatarUrl: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    authRepository: AuthRepository,
    private val shortcutManager: AppShortcutManager,
    private val signOutUseCase: SignOutUseCase,
) : BaseViewModel() {

    val uiState: StateFlow<SettingsUiState> = authRepository.session
        .map { session ->
            SettingsUiState(
                displayName = session?.user?.displayName.orEmpty(),
                userEmail = session?.user?.email.orEmpty(),
                avatarUrl = session?.user?.avatarUrl,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun signOut() {
        viewModelScope.launch {
            shortcutManager.removeAllDynamicShortcuts()
            signOutUseCase()
        }
    }
}
