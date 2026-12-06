package com.example.shine.feature.alarm.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.BackStackMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.alarm.AlarmConstants
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.core.navigation.rememberDetailOnBack
import com.example.shine.feature.alarm.AlarmRoute
import com.example.shine.feature.alarm.AlarmViewModel
import com.example.shine.feature.alarm.api.AlarmListNavKey
import com.example.shine.feature.home.api.HomeNavKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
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

    @IntoSet
    @Provides
    fun provideAlarmDeepLinkMatcher(): BackStackMatcher<*, NavKey> =
        UriDeepLinkMatcher(
            uriPattern = DeepLinkUri(AlarmConstants.OPEN_ALARMS_URI),
            serializer = AlarmListNavKey.serializer(),
        ).withBackStack { matchResult ->
            listOf<NavKey>(HomeNavKey, matchResult.key)
        }
}
