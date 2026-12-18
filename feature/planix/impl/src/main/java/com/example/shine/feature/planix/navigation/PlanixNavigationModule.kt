package com.example.shine.feature.planix.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.core.navigation.rememberDetailOnBack
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.planix.PlanixDetailPlaceholder
import com.example.shine.feature.planix.PlanixDetailRoute
import com.example.shine.feature.planix.PlanixDetailViewModel
import com.example.shine.feature.planix.PlanixListRoute
import com.example.shine.feature.planix.PlanixListViewModel
import com.example.shine.feature.planix.api.PlanixDetailNavKey
import com.example.shine.feature.planix.api.PlanixListNavKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
object PlanixNavigationModule {

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    @Provides
    @IntoSet
    fun providePlanixEntries(): EntryProviderInstaller = entryProviderInstaller { navigator ->
        entry<PlanixListNavKey>(
            metadata = ListDetailSceneStrategy.listPane(
                detailPlaceholder = { PlanixDetailPlaceholder() },
            ),
        ) {
            val viewModel = hiltViewModel<PlanixListViewModel>()
            val selectedProjectId =
                (navigator.backStack.lastOrNull { it is PlanixDetailNavKey } as? PlanixDetailNavKey)?.projectId
            PlanixListRoute(
                viewModel = viewModel,
                selectedProjectId = selectedProjectId,
                onBack = { navigator.popUntil(HomeNavKey) },
                onProjectClick = { project ->
                    navigator.popUntil(PlanixListNavKey)
                    navigator.navigate(PlanixDetailNavKey(project.id))
                },
            )
        }

        entry<PlanixDetailNavKey>(
            metadata = ListDetailSceneStrategy.detailPane(),
        ) { key ->
            val viewModel = hiltViewModel<PlanixDetailViewModel, PlanixDetailViewModel.Factory>(
                creationCallback = { factory -> factory.create(key.projectId) },
            )
            PlanixDetailRoute(
                viewModel = viewModel,
                onBack = rememberDetailOnBack(navigator),
            )
        }
    }
}
