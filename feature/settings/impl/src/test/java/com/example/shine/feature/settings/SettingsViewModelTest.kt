package com.example.shine.feature.settings

import androidx.biometric.BiometricPrompt
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.model.AppLanguage
import com.example.shine.core.model.AppRemoteConfig
import com.example.shine.core.model.AppTheme
import com.example.shine.core.model.BiometricAvailability
import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.domain.FakeSignOutUseCase
import com.example.shine.core.testing.repository.FakeAuthRepository
import com.example.shine.core.testing.repository.FakeDmLockRepository
import com.example.shine.core.testing.repository.FakeRemoteConfigRepository
import com.example.shine.core.testing.repository.FakeThemeRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.core.testing.util.FakeAppLocaleManager
import com.example.shine.feature.shortcut.api.FakeAppShortcutManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository(initialSession = testSession())
    private val dmLockRepository = FakeDmLockRepository()
    private val shortcutManager = FakeAppShortcutManager()
    private val signOutUseCase = FakeSignOutUseCase()
    private val appLocaleManager = FakeAppLocaleManager()
    private val themeRepository = FakeThemeRepository()
    private val remoteConfigRepository = FakeRemoteConfigRepository()

    @Test
    fun signedInUser_onInit_exposesProfileDetailsAndDefaultLanguage() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals("https://example.com/avatar.jpg", state.avatarUrl)
        assertEquals("Jane Doe", state.displayName)
        assertEquals("jane@example.com", state.userEmail)
        assertEquals(AppLanguage.SYSTEM, state.currentLanguage)
        assertEquals(AppTheme.SYSTEM, state.currentTheme)
        assertEquals(BiometricAvailability.UNAVAILABLE, state.biometricAvailability)
        assertFalse(state.isDmLockEnabled)
    }

    @Test
    fun setTheme_updatesThemeRepositoryAndUiState() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.setTheme(AppTheme.OCEAN)

        assertEquals(AppTheme.OCEAN, viewModel.uiState.value.currentTheme)
    }

    @Test
    fun setLanguage_updatesLocaleManagerAndUiState() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.setLanguage(AppLanguage.VIETNAMESE)

        assertEquals(AppLanguage.VIETNAMESE, appLocaleManager.currentLanguage.value)
        assertEquals(AppLanguage.VIETNAMESE, viewModel.uiState.value.currentLanguage)
    }

    @Test
    fun signOut_whenInvoked_clearsShortcutsAndSignsOut() = runTest {
        val viewModel = createViewModel()

        viewModel.signOut()

        assertTrue(signOutUseCase.isSignedOut)
        assertEquals(1, shortcutManager.removeAllCalls)
    }

    @Test
    fun remoteConfigMapFlag_updatesUiStateReactively() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertTrue(viewModel.uiState.value.isMapFeatureEnabled)

        remoteConfigRepository.setConfig(AppRemoteConfig(isMapFeatureEnabled = false))
        assertFalse(viewModel.uiState.value.isMapFeatureEnabled)
    }

    @Test
    fun setDmLockEnabled_whenToggled_persistsAndUpdatesUiState() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.setDmLockEnabled(enabled = true)
        assertTrue(viewModel.uiState.value.isDmLockEnabled)

        viewModel.setDmLockEnabled(enabled = false)
        assertFalse(viewModel.uiState.value.isDmLockEnabled)
    }

    @Test
    fun refreshBiometricAvailability_whenChanged_updatesUiState() = runTest {
        dmLockRepository.availability = BiometricAvailability.NOT_ENROLLED
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        viewModel.refreshBiometricAvailability()
        assertEquals(BiometricAvailability.NOT_ENROLLED, viewModel.uiState.value.biometricAvailability)

        dmLockRepository.availability = BiometricAvailability.AVAILABLE
        viewModel.refreshBiometricAvailability()

        assertEquals(BiometricAvailability.AVAILABLE, viewModel.uiState.value.biometricAvailability)
    }

    @Test
    fun dmLockUnavailable_onInit_exposesUnavailableState() = runTest {
        dmLockRepository.availability = BiometricAvailability.UNAVAILABLE
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        assertEquals(BiometricAvailability.UNAVAILABLE, viewModel.uiState.value.biometricAvailability)
    }

    @Test
    fun resolveDmLockErrorMessage_whenUserCancels_returnsNull() {
        assertNull(resolveDmLockErrorMessage(BiometricPrompt.ERROR_USER_CANCELED))
        assertNull(resolveDmLockErrorMessage(BiometricPrompt.ERROR_NEGATIVE_BUTTON))
        assertNull(resolveDmLockErrorMessage(BiometricPrompt.ERROR_CANCELED))
    }

    @Test
    fun resolveDmLockErrorMessage_whenLockout_returnsLockoutMessage() {
        assertEquals(
            UiText.Resource(R.string.settings_dm_lock_error_lockout),
            resolveDmLockErrorMessage(BiometricPrompt.ERROR_LOCKOUT),
        )
    }

    @Test
    fun resolveDmLockErrorMessage_whenLockoutPermanent_returnsPermanentLockoutMessage() {
        assertEquals(
            UiText.Resource(R.string.settings_dm_lock_error_lockout_permanent),
            resolveDmLockErrorMessage(BiometricPrompt.ERROR_LOCKOUT_PERMANENT),
        )
    }

    @Test
    fun resolveDmLockErrorMessage_whenHardwareError_returnsGenericMessage() {
        assertEquals(
            UiText.Resource(R.string.settings_dm_lock_error_generic),
            resolveDmLockErrorMessage(BiometricPrompt.ERROR_HW_UNAVAILABLE),
        )
    }

    private fun createViewModel() = SettingsViewModel(
        authRepository = authRepository,
        dmLockRepository = dmLockRepository,
        shortcutManager = shortcutManager,
        signOutUseCase = signOutUseCase,
        appLocaleManager = appLocaleManager,
        themeRepository = themeRepository,
        remoteConfigRepository = remoteConfigRepository,
    )
}
