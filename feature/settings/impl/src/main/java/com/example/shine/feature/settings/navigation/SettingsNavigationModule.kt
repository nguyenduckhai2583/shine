package com.example.shine.feature.settings.navigation

import com.example.shine.feature.alarm.api.AlarmListNavKey
import com.example.shine.feature.home.HomeTab
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.home.api.HomeTabContentProvider
import com.example.shine.feature.home.api.HomeTabKey
import com.example.shine.feature.map.api.MapNavKey
import com.example.shine.feature.planix.api.PlanixListNavKey
import com.example.shine.feature.profile.api.ProfileNavKey
import com.example.shine.feature.settings.SettingsRoute
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap

@Module
@InstallIn(SingletonComponent::class)
object SettingsNavigationModule {

    @Provides
    @IntoMap
    @HomeTabKey(HomeTab.Settings)
    fun provideSettingsTabContent(): HomeTabContentProvider = HomeTabContentProvider { navigator ->
        SettingsRoute(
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
        )
    }
}
