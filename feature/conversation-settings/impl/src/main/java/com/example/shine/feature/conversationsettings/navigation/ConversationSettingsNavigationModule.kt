package com.example.shine.feature.conversationsettings.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.feature.conversationsettings.ConversationSettingsRoute
import com.example.shine.feature.conversationsettings.ConversationSettingsViewModel
import com.example.shine.feature.conversationsettings.api.ConversationSettingsNavKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
object ConversationSettingsNavigationModule {

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    @Provides
    @IntoSet
    fun provideConversationSettingsEntry(): EntryProviderInstaller = entryProviderInstaller { navigator ->
        entry<ConversationSettingsNavKey>(
            metadata = ListDetailSceneStrategy.detailPane(),
        ) { key ->
            val viewModel =
                hiltViewModel<ConversationSettingsViewModel, ConversationSettingsViewModel.Factory>(
                    creationCallback = { factory ->
                        factory.create(
                            key.conversationId,
                            key.type,
                        )
                    },
                )
            ConversationSettingsRoute(
                viewModel = viewModel,
                onBack = { navigator.pop() },
            )
        }
    }
}
