package com.example.shine.feature.share.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.BackStackMatcher
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.share.ShareRoute
import com.example.shine.feature.share.ShareViewModel
import com.example.shine.feature.share.api.ShareNavKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
object ShareNavigationModule {

    @Provides
    @IntoSet
    fun provideShareEntry(): EntryProviderInstaller = entryProviderInstaller { navigator ->
        entry<ShareNavKey> { key ->
            val viewModel =
                hiltViewModel<ShareViewModel, ShareViewModel.Factory>(
                    creationCallback = { factory -> factory.create(key.imageUris) },
                )
            ShareRoute(
                viewModel = viewModel,
                onBack = { navigator.pop() },
            )
        }
    }

    @IntoSet
    @Provides
    fun provideShareMatcher(): BackStackMatcher<*, NavKey> =
        ShareIntentMatcher().withBackStack { matchResult ->
            listOf<NavKey>(HomeNavKey, matchResult.key)
        }
}
