package com.example.shine.feature.settings.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import com.example.shine.core.domain.RunRewardedActionUseCase
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.core.navigation.rememberDetailOnBack
import com.example.shine.feature.alarm.api.AlarmListNavKey
import com.example.shine.feature.home.HomeTab
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.home.api.HomeTabContentProvider
import com.example.shine.feature.home.api.HomeTabKey
import com.example.shine.feature.map.api.MapNavKey
import com.example.shine.feature.planix.api.PlanixListNavKey
import com.example.shine.feature.profile.api.ProfileNavKey
import com.example.shine.feature.recorder.api.VoiceRecorderNavKey
import com.example.shine.feature.settings.SettingsRoute
import com.example.shine.feature.settings.meeting.MeetingNavKey
import com.example.shine.feature.settings.meeting.MeetingRoute
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoMap
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
object SettingsNavigationModule {

    @Provides
    @IntoMap
    @HomeTabKey(HomeTab.Settings)
    fun provideSettingsTabContent(
        runRewardedAction: RunRewardedActionUseCase,
    ): HomeTabContentProvider = HomeTabContentProvider { navigator ->
        val activity = LocalActivity.current
        val openAlarm = {
            navigator.popUntil(HomeNavKey)
            navigator.navigate(AlarmListNavKey)
        }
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
                if (activity != null) {
                    runRewardedAction.execute(
                        activity = activity,
                        onGranted = openAlarm,
                        onUnavailable = openAlarm,
                    )
                } else {
                    openAlarm()
                }
            },
            onMapClick = {
                navigator.popUntil(HomeNavKey)
                navigator.navigate(MapNavKey)
            },
            onVoiceRecorderClick = {
                navigator.popUntil(HomeNavKey)
                navigator.navigate(VoiceRecorderNavKey)
            },
            onMeetingClick = {
                navigator.popUntil(HomeNavKey)
                navigator.navigate(MeetingNavKey)
            },
        )
    }

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    @Provides
    @IntoSet
    fun provideMeetingEntry(): EntryProviderInstaller = entryProviderInstaller { navigator ->
        entry<MeetingNavKey>(
            metadata = ListDetailSceneStrategy.detailPane(),
        ) {
            MeetingRoute(
                onBack = rememberDetailOnBack(navigator),
                onCloseToHome = { navigator.popUntil(HomeNavKey) },
            )
        }
    }
}
