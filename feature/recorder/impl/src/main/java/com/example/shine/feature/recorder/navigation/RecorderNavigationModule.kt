package com.example.shine.feature.recorder.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.core.navigation.rememberDetailOnBack
import com.example.shine.feature.recorder.VoiceRecorderRoute
import com.example.shine.feature.recorder.api.VoiceRecorderNavKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
object RecorderNavigationModule {

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    @Provides
    @IntoSet
    fun provideVoiceRecorderEntry(): EntryProviderInstaller = entryProviderInstaller { navigator ->
        entry<VoiceRecorderNavKey>(
            metadata = ListDetailSceneStrategy.detailPane(),
        ) {
            VoiceRecorderRoute(
                onBack = rememberDetailOnBack(navigator),
            )
        }
    }
}
