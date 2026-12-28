package com.example.shine.feature.settings

import androidx.lifecycle.viewModelScope
import com.example.shine.core.common.base.BaseViewModel
import com.example.shine.core.data.locale.AppLocaleManager
import com.example.shine.core.data.repository.AuthRepository
import com.example.shine.core.data.repository.DmLockRepository
import com.example.shine.core.data.repository.RemoteConfigRepository
import com.example.shine.core.data.repository.ThemeRepository
import com.example.shine.core.domain.SignOutUseCase
import com.example.shine.core.model.AppLanguage
import com.example.shine.core.model.AppTheme
import com.example.shine.core.model.BiometricAvailability
import com.example.shine.feature.shortcut.api.AppShortcutManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val displayName: String = "",
    val userEmail: String = "",
    val avatarUrl: String? = null,
    val currentLanguage: AppLanguage = AppLanguage.SYSTEM,
    val currentTheme: AppTheme = AppTheme.SYSTEM,
    val isMapFeatureEnabled: Boolean = true,
    val biometricAvailability: BiometricAvailability = BiometricAvailability.UNAVAILABLE,
    val isDmLockEnabled: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    authRepository: AuthRepository,
    private val dmLockRepository: DmLockRepository,
    private val shortcutManager: AppShortcutManager,
    private val signOutUseCase: SignOutUseCase,
    private val appLocaleManager: AppLocaleManager,
    private val themeRepository: ThemeRepository,
    remoteConfigRepository: RemoteConfigRepository,
) : BaseViewModel() {

    private val biometricAvailability = MutableStateFlow(BiometricAvailability.UNAVAILABLE)
    private var refreshAvailabilityJob: Job? = null

    private val baseState = combine(
        authRepository.session,
        appLocaleManager.currentLanguage,
        themeRepository.appTheme,
        remoteConfigRepository.config,
    ) { session, currentLanguage, currentTheme, remoteConfig ->
        SettingsUiState(
            displayName = session?.user?.displayName.orEmpty(),
            userEmail = session?.user?.email.orEmpty(),
            avatarUrl = session?.user?.avatarUrl,
            currentLanguage = currentLanguage,
            currentTheme = currentTheme,
            isMapFeatureEnabled = remoteConfig.isMapFeatureEnabled,
        )
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        baseState,
        biometricAvailability,
        dmLockRepository.isDmLockEnabled,
    ) { base, availability, isDmLockEnabled ->
        base.copy(
            biometricAvailability = availability,
            isDmLockEnabled = isDmLockEnabled,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(
            currentLanguage = appLocaleManager.currentLanguage.value,
            isMapFeatureEnabled = remoteConfigRepository.config.value.isMapFeatureEnabled,
        ),
    )

    fun refreshBiometricAvailability() {
        refreshAvailabilityJob?.cancel()
        refreshAvailabilityJob = viewModelScope.launch {
            biometricAvailability.value = dmLockRepository.checkAvailability()
        }
    }

    fun setDmLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            dmLockRepository.setDmLockEnabled(enabled)
        }
    }

    fun setLanguage(language: AppLanguage) {
        appLocaleManager.setLanguage(language)
    }

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch {
            themeRepository.setAppTheme(theme)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            shortcutManager.removeAllDynamicShortcuts()
            signOutUseCase()
        }
    }
}
