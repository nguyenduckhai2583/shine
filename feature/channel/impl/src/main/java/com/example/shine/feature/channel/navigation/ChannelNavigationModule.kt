package com.example.shine.feature.channel.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.core.navigation.rememberDetailOnBack
import com.example.shine.feature.channel.ChannelDetailRoute
import com.example.shine.feature.channel.ChannelDetailViewModel
import com.example.shine.feature.channel.ChannelsRoute
import com.example.shine.feature.channel.api.ChannelDetailNavKey
import com.example.shine.feature.conversationsettings.ConversationType
import com.example.shine.feature.conversationsettings.api.ConversationSettingsNavKey
import com.example.shine.feature.home.HomeTab
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.home.api.HomeTabContentProvider
import com.example.shine.feature.home.api.HomeTabKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ElementsIntoSet
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
object ChannelNavigationModule {

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    @Provides
    @IntoSet
    fun provideChannelDetailEntry(): EntryProviderInstaller = entryProviderInstaller { navigator ->
        entry<ChannelDetailNavKey>(
            metadata = ListDetailSceneStrategy.detailPane(),
        ) { key ->
            val viewModel =
                hiltViewModel<ChannelDetailViewModel, ChannelDetailViewModel.Factory>(
                    creationCallback = { factory ->
                        factory.create(
                            channelId = key.channelId,
                            messageId = key.messageId,
                            shareImageUris = key.shareImageUris,
                        )
                    },
                )
            ChannelDetailRoute(
                viewModel = viewModel,
                channelId = key.channelId,
                onBack = rememberDetailOnBack(navigator),
                onNavigateToSettings = {
                    navigator.navigate(
                        ConversationSettingsNavKey(key.channelId, ConversationType.CHANNEL),
                    )
                },
            )
        }
    }

    @Provides
    @IntoMap
    @HomeTabKey(HomeTab.Channels)
    fun provideChannelsTabContent(): HomeTabContentProvider = HomeTabContentProvider { navigator ->
        val selectedChannelId =
            (navigator.backStack.lastOrNull { it is ChannelDetailNavKey } as? ChannelDetailNavKey)?.channelId
        ChannelsRoute(
            selectedChannelId = selectedChannelId,
            onChannelClick = { channel ->
                navigator.popUntil(HomeNavKey)
                navigator.navigate(ChannelDetailNavKey(channel.id))
            },
        )
    }

    @Provides
    @ElementsIntoSet
    fun provideChannelDeepLinkMatchers(
        config: DeepLinkConfig,
    ): Set<@JvmSuppressWildcards DeepLinkMatcher<NavKey, *>> =
        channelDeepLinkMatchers(config)
}
