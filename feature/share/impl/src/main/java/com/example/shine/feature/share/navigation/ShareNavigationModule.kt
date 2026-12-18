package com.example.shine.feature.share.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.feature.share.ShareRoute
import com.example.shine.feature.share.ShareViewModel
import com.example.shine.feature.share.api.ShareNavKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ElementsIntoSet
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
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

    @Provides
    @ElementsIntoSet
    fun provideShareDeepLinkMatchers(): Set<@JvmSuppressWildcards DeepLinkMatcher<NavKey, *>> =
        shareDeepLinkMatchers()
}
