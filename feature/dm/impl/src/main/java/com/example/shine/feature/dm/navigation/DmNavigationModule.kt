package com.example.shine.feature.dm.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.deeplink.AppDeepLinkMatcher
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.core.navigation.rememberDetailOnBack
import com.example.shine.feature.conversationsettings.ConversationType
import com.example.shine.feature.conversationsettings.api.ConversationSettingsNavKey
import com.example.shine.feature.dm.DirectMessageDetailRoute
import com.example.shine.feature.dm.DirectMessageDetailViewModel
import com.example.shine.feature.dm.DmsRoute
import com.example.shine.feature.dm.api.DirectMessageDetailNavKey
import com.example.shine.feature.dm.api.DmDeepLinks
import com.example.shine.feature.home.HomeTab
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.home.api.HomeTabContentProvider
import com.example.shine.feature.home.api.HomeTabKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
object DmNavigationModule {

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    @Provides
    @IntoSet
    fun provideDmDetailEntry(): EntryProviderInstaller = entryProviderInstaller { navigator ->
        entry<DirectMessageDetailNavKey>(
            metadata = ListDetailSceneStrategy.detailPane(),
        ) { key ->
            val viewModel =
                hiltViewModel<DirectMessageDetailViewModel, DirectMessageDetailViewModel.Factory>(
                    creationCallback = { factory -> factory.create(key.dmId, key.shareImageUris) },
                )
            DirectMessageDetailRoute(
                viewModel = viewModel,
                onBack = rememberDetailOnBack(navigator),
                onNavigateToSettings = {
                    navigator.navigate(
                        ConversationSettingsNavKey(key.dmId, ConversationType.DM),
                    )
                },
            )
        }
    }

    @Provides
    @IntoMap
    @HomeTabKey(HomeTab.Dms)
    fun provideDmsTabContent(): HomeTabContentProvider = HomeTabContentProvider { navigator ->
        val selectedDmId =
            (navigator.backStack.lastOrNull { it is DirectMessageDetailNavKey } as? DirectMessageDetailNavKey)?.dmId
        DmsRoute(
            selectedDmId = selectedDmId,
            onDmClick = { dm ->
                navigator.popUntil(HomeNavKey)
                navigator.navigate(DirectMessageDetailNavKey(dm.id))
            },
        )
    }

    @IntoSet
    @Provides
    fun provideDmDeepLinkMatcher(
        config: DeepLinkConfig,
    ): DeepLinkMatcher<NavKey, *> =
        AppDeepLinkMatcher(
            baseHost = config.host,
            uriPattern = DeepLinkUri(DmDeepLinks.dmPattern(config.host)),
            serializer = DirectMessageDetailNavKey.serializer(),
        ).withBackStack { matchResult ->
            listOf<NavKey>(HomeNavKey, matchResult.key)
        }

    @IntoSet
    @Provides
    fun provideDmWithMessageDeepLinkMatcher(
        config: DeepLinkConfig,
    ): DeepLinkMatcher<NavKey, *> =
        AppDeepLinkMatcher(
            baseHost = config.host,
            uriPattern = DeepLinkUri(DmDeepLinks.dmWithMessagePattern(config.host)),
            serializer = DirectMessageDetailNavKey.serializer(),
        ).withBackStack { matchResult ->
            listOf<NavKey>(HomeNavKey, matchResult.key)
        }

    @IntoSet
    @Provides
    fun provideDmDirectShareMatcher(): DeepLinkMatcher<NavKey, *> =
        DmDirectShareMatcher().withBackStack { matchResult ->
            listOf<NavKey>(HomeNavKey, matchResult.key)
        }
}
