package com.example.shine.feature.alarm.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.core.navigation.rememberDetailOnBack
import com.example.shine.feature.alarm.AlarmRoute
import com.example.shine.feature.alarm.AlarmViewModel
import com.example.shine.feature.alarm.api.AlarmListNavKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ElementsIntoSet
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
object AlarmNavigationModule {

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    @Provides
    @IntoSet
    fun provideAlarmEntry(): EntryProviderInstaller = entryProviderInstaller { navigator ->
        entry<AlarmListNavKey>(
            metadata = ListDetailSceneStrategy.detailPane(),
        ) {
            val viewModel = hiltViewModel<AlarmViewModel>()
            AlarmRoute(
                viewModel = viewModel,
                onBack = rememberDetailOnBack(navigator),
            )
        }
    }

    @Provides
    @ElementsIntoSet
    fun provideAlarmDeepLinkMatchers(): Set<@JvmSuppressWildcards DeepLinkMatcher<NavKey, *>> =
        alarmDeepLinkMatchers()
}
