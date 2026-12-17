package com.example.shine.ui.update

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.viewModelScope
import com.example.shine.core.common.base.BaseViewModel
import com.example.shine.core.data.repository.RemoteConfigRepository
import com.example.shine.update.AppVersionProvider
import com.example.shine.update.InAppUpdateCheckResult
import com.example.shine.update.InAppUpdateManager
import com.example.shine.update.InAppUpdateRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class InAppUpdateUiState(
    val isForceUpdateRequired: Boolean = false,
    val showForceUpdateFallback: Boolean = false,
    val isFlexibleUpdateDownloaded: Boolean = false,
    val pendingLaunchRequest: InAppUpdateRequest? = null,
)

@HiltViewModel
class InAppUpdateViewModel @Inject constructor(
    remoteConfigRepository: RemoteConfigRepository,
    appVersionProvider: AppVersionProvider,
    private val inAppUpdateManager: InAppUpdateManager,
) : BaseViewModel() {

    private val isForceUpdateRequiredFlow = remoteConfigRepository.config
        .map { it.minVersionCode > appVersionProvider.versionCode() }
        .distinctUntilChanged()

    private val _uiState = MutableStateFlow(InAppUpdateUiState())
    val uiState: StateFlow<InAppUpdateUiState> = _uiState.asStateFlow()

    private var checkUpdateJob: Job? = null
    private var isUpdateFlowActive = false
    private var hasCheckedFlexibleUpdate = false

    init {
        viewModelScope.launch {
            inAppUpdateManager.observeInstallDownloaded().collect {
                _uiState.update { it.copy(isFlexibleUpdateDownloaded = true) }
            }
        }

        viewModelScope.launch {
            isForceUpdateRequiredFlow.collect { required ->
                _uiState.update {
                    it.copy(
                        isForceUpdateRequired = required,
                        showForceUpdateFallback = false,
                    )
                }
                if (required || !hasCheckedFlexibleUpdate) {
                    requestUpdateCheck(forceImmediate = required)
                }
            }
        }
    }

    fun onAppResumed() {
        val state = _uiState.value
        if (isUpdateFlowActive) return
        if (state.isForceUpdateRequired && state.showForceUpdateFallback) return
        requestUpdateCheck(forceImmediate = state.isForceUpdateRequired)
    }

    fun onRetryForceUpdate() {
        requestUpdateCheck(forceImmediate = _uiState.value.isForceUpdateRequired)
    }

    fun launchUpdateRequest(
        request: InAppUpdateRequest,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
    ) {
        val started = inAppUpdateManager.startUpdateFlow(request, launcher)
        _uiState.update { current ->
            current.copy(
                pendingLaunchRequest = null,
                showForceUpdateFallback = if (!started && current.isForceUpdateRequired) {
                    true
                } else {
                    current.showForceUpdateFallback
                },
            )
        }
        if (!started) {
            isUpdateFlowActive = false
        }
    }

    fun onUpdateFlowResult(isSuccess: Boolean) {
        isUpdateFlowActive = false
        if (!isSuccess && _uiState.value.isForceUpdateRequired) {
            _uiState.update { it.copy(showForceUpdateFallback = true) }
        }
    }

    fun onCompleteFlexibleUpdate() {
        viewModelScope.launch {
            inAppUpdateManager.completeUpdate()
        }
    }

    private fun requestUpdateCheck(forceImmediate: Boolean) {
        if (isUpdateFlowActive || checkUpdateJob?.isActive == true) return

        checkUpdateJob = viewModelScope.launch {
            val result = inAppUpdateManager.checkForUpdate(isForceUpdateRequired = forceImmediate)
            when (result) {
                is InAppUpdateCheckResult.StartImmediate -> {
                    isUpdateFlowActive = true
                    _uiState.update {
                        it.copy(
                            showForceUpdateFallback = false,
                            pendingLaunchRequest = result.request,
                        )
                    }
                }

                is InAppUpdateCheckResult.StartFlexible -> {
                    if (!hasCheckedFlexibleUpdate) {
                        hasCheckedFlexibleUpdate = true
                        isUpdateFlowActive = true
                        _uiState.update {
                            it.copy(pendingLaunchRequest = result.request)
                        }
                    }
                }

                InAppUpdateCheckResult.Downloaded -> {
                    hasCheckedFlexibleUpdate = true
                    _uiState.update { it.copy(isFlexibleUpdateDownloaded = true) }
                }

                InAppUpdateCheckResult.Unavailable -> {
                    if (_uiState.value.isForceUpdateRequired) {
                        _uiState.update { it.copy(showForceUpdateFallback = true) }
                    }
                }

                InAppUpdateCheckResult.NoUpdate -> {
                    hasCheckedFlexibleUpdate = true
                }
            }
        }
    }
}
