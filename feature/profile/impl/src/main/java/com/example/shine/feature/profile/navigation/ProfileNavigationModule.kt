package com.example.shine.feature.profile.navigation

import android.os.Bundle
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.BackStackMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.IntentExtrasKey
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.core.navigation.rememberDetailOnBack
import com.example.shine.core.shortcut.AppShortcutManager
import com.example.shine.feature.camera.api.CameraCaptureNavKey
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.profile.ProfileRoute
import com.example.shine.feature.profile.ProfileViewModel
import com.example.shine.feature.profile.api.PROFILE_AVATAR_RESULT_KEY
import com.example.shine.feature.profile.api.ProfileNavKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
object ProfileNavigationModule {

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    @Provides
    @IntoSet
    fun provideProfileEntry(): EntryProviderInstaller = entryProviderInstaller { navigator ->
        entry<ProfileNavKey>(
            metadata = ListDetailSceneStrategy.detailPane(),
        ) {
            val viewModel = hiltViewModel<ProfileViewModel>()
            ProfileRoute(
                viewModel = viewModel,
                onBack = rememberDetailOnBack(navigator),
                onOpenCamera = {
                    navigator.navigate(CameraCaptureNavKey(resultKey = PROFILE_AVATAR_RESULT_KEY))
                },
            )
        }
    }

    @IntoSet
    @Provides
    fun provideProfileShortcutMatcher(): BackStackMatcher<*, NavKey> =
        ProfileShortcutMatcher().withBackStack { matchResult ->
            listOf<NavKey>(HomeNavKey, matchResult.key)
        }
}

internal class ProfileShortcutMatcher :
    DeepLinkMatcher<ProfileNavKey, DeepLinkMatcher.MatchResult<ProfileNavKey>>() {

    override fun matchRequest(request: DeepLinkRequest): MatchResult<ProfileNavKey>? {
        val bundle: Bundle = request.extras[DeepLinkRequest.IntentExtrasKey] ?: return null
        val shortcutAction = bundle.getString(AppShortcutManager.EXTRA_SHORTCUT_ACTION)
        if (shortcutAction != AppShortcutManager.ACTION_OPEN_PROFILE) return null
        return MatchResult(ProfileNavKey)
    }
}
