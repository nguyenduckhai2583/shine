package com.example.shine.feature.map.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.core.navigation.rememberDetailOnBack
import com.example.shine.feature.map.MapRoute
import com.example.shine.feature.map.MapViewModel
import com.example.shine.feature.map.api.MapNavKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ElementsIntoSet
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
object MapNavigationModule {

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    @Provides
    @IntoSet
    fun provideMapEntry(): EntryProviderInstaller = entryProviderInstaller { navigator ->
        entry<MapNavKey>(
            metadata = ListDetailSceneStrategy.detailPane(),
        ) {
            val viewModel = hiltViewModel<MapViewModel>()
            MapRoute(
                viewModel = viewModel,
                onBack = rememberDetailOnBack(navigator),
            )
        }
    }

    @Provides
    @ElementsIntoSet
    fun provideMapDeepLinkMatchers(): Set<@JvmSuppressWildcards DeepLinkMatcher<NavKey, *>> = mapDeepLinkMatchers()
}
