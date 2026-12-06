package com.example.shine.feature.home.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.feature.alarm.api.AlarmListNavKey
import com.example.shine.feature.home.HomeRoute
import com.example.shine.feature.home.HomeTab
import com.example.shine.feature.home.HomeViewModel
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.home.api.HomeTabContentProvider
import com.example.shine.feature.home.components.HomeDetailPlaceholder
import com.example.shine.feature.map.api.MapNavKey
import com.example.shine.feature.planix.api.PlanixListNavKey
import com.example.shine.feature.profile.api.ProfileNavKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dagger.multibindings.Multibinds

@Module
@InstallIn(SingletonComponent::class)
abstract class HomeNavigationModule {

    @Multibinds
    abstract fun bindHomeTabContentProviders(): Map<HomeTab, @JvmSuppressWildcards HomeTabContentProvider>

    companion object {
        @OptIn(ExperimentalMaterial3AdaptiveApi::class)
        @Provides
        @IntoSet
        fun provideHomeEntry(
            tabProviders: Map<HomeTab, @JvmSuppressWildcards HomeTabContentProvider>,
        ): EntryProviderInstaller = entryProviderInstaller { navigator ->
            entry<HomeNavKey>(
                metadata = ListDetailSceneStrategy.listPane(
                    detailPlaceholder = { HomeDetailPlaceholder() },
                ),
            ) {
                val viewModel = hiltViewModel<HomeViewModel>()
                HomeRoute(
                    viewModel = viewModel,
                    channelsContent = {
                        tabProviders[HomeTab.Channels]?.Content(navigator)
                    },
                    dmsContent = {
                        tabProviders[HomeTab.Dms]?.Content(navigator)
                    },
                    onPlanixClick = {
                        navigator.popUntil(HomeNavKey)
                        navigator.navigate(PlanixListNavKey)
                    },
                    onProfileClick = {
                        navigator.popUntil(HomeNavKey)
                        navigator.navigate(ProfileNavKey)
                    },
                    onAlarmClick = {
                        navigator.popUntil(HomeNavKey)
                        navigator.navigate(AlarmListNavKey)
                    },
                    onMapClick = {
                        navigator.popUntil(HomeNavKey)
                        navigator.navigate(MapNavKey)
                    },
                    onTabSelected = {
                        navigator.popUntil(HomeNavKey)
                    },
                )
            }
        }
    }
}
