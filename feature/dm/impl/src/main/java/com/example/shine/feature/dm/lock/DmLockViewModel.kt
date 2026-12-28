package com.example.shine.feature.dm.lock

import androidx.biometric.BiometricPrompt
import androidx.lifecycle.viewModelScope
import com.example.shine.core.common.base.BaseViewModel
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.data.lock.DmLockManager
import com.example.shine.core.model.DmLockState
import com.example.shine.feature.dm.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class DmLockUiState(
    val lockState: DmLockState = DmLockState.LOADING,
    val errorMessage: UiText? = null,
)

@HiltViewModel
class DmLockViewModel @Inject constructor(
    private val dmLockManager: DmLockManager,
) : BaseViewModel() {

    private val errorMessage = MutableStateFlow<UiText?>(null)

    val uiState: StateFlow<DmLockUiState> = combine(
        dmLockManager.lockState.onEach { state ->
            if (state != DmLockState.LOCKED) {
                errorMessage.value = null
            }
        },
        errorMessage,
    ) { lockState, error ->
        DmLockUiState(
            lockState = lockState,
            errorMessage = if (lockState == DmLockState.LOCKED) error else null,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DmLockUiState(lockState = dmLockManager.lockState.value),
    )

    fun onUnlockSucceeded() {
        errorMessage.value = null
        dmLockManager.unlock()
    }

    fun onClearError() {
        errorMessage.value = null
    }

    fun onUnlockError(errorCode: Int) {
        errorMessage.value = when (errorCode) {
            BiometricPrompt.ERROR_USER_CANCELED,
            BiometricPrompt.ERROR_NEGATIVE_BUTTON,
            BiometricPrompt.ERROR_CANCELED,
            -> null

            BiometricPrompt.ERROR_LOCKOUT -> UiText.Resource(R.string.dm_lock_error_lockout)

            BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> UiText.Resource(R.string.dm_lock_error_lockout_permanent)

            else -> UiText.Resource(R.string.dm_lock_error_generic)
        }
    }
}
