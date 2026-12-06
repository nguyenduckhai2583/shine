package com.example.shine.feature.channel.navigation

import android.os.Bundle
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.BackStackMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.IntentExtrasKey
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.deeplink.AppDeepLinkMatcher
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.core.navigation.rememberDetailOnBack
import com.example.shine.core.shortcut.AppShortcutManager
import com.example.shine.feature.channel.ChannelDetailRoute
import com.example.shine.feature.channel.ChannelDetailViewModel
import com.example.shine.feature.channel.ChannelsRoute
import com.example.shine.feature.channel.api.ChannelDeepLinks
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
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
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
                    creationCallback = { factory -> factory.create(key.channelId) },
                )
            ChannelDetailRoute(
                viewModel = viewModel,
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

    @IntoSet
    @Provides
    fun provideChannelDeepLinkMatcher(
        config: DeepLinkConfig,
    ): BackStackMatcher<*, NavKey> =
        AppDeepLinkMatcher(
            baseHost = config.host,
            uriPattern = DeepLinkUri(ChannelDeepLinks.channelPattern(config.host)),
            serializer = ChannelDetailNavKey.serializer(),
        ).withBackStack { matchResult ->
            listOf<NavKey>(HomeNavKey, matchResult.key)
        }

    @IntoSet
    @Provides
    fun provideChannelWithMessageDeepLinkMatcher(
        config: DeepLinkConfig,
    ): BackStackMatcher<*, NavKey> =
        AppDeepLinkMatcher(
            baseHost = config.host,
            uriPattern = DeepLinkUri(ChannelDeepLinks.channelWithMessagePattern(config.host)),
            serializer = ChannelDetailNavKey.serializer(),
        ).withBackStack { matchResult ->
            listOf<NavKey>(HomeNavKey, matchResult.key)
        }

    @IntoSet
    @Provides
    fun provideChannelShortcutMatcher(): BackStackMatcher<*, NavKey> =
        ChannelShortcutMatcher().withBackStack { matchResult ->
            listOf<NavKey>(HomeNavKey, matchResult.key)
        }
}

internal class ChannelShortcutMatcher :
    DeepLinkMatcher<ChannelDetailNavKey, DeepLinkMatcher.MatchResult<ChannelDetailNavKey>>() {

    override fun matchRequest(request: DeepLinkRequest): MatchResult<ChannelDetailNavKey>? {
        val bundle: Bundle = request.extras[DeepLinkRequest.IntentExtrasKey] ?: return null
        val channelId = bundle.getString(AppShortcutManager.EXTRA_CHANNEL_ID)
        if (channelId.isNullOrBlank()) return null
        return MatchResult(ChannelDetailNavKey(channelId = channelId))
    }
}
