package com.example.shine.feature.workspace.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.feature.workspace.WorkspaceListRoute
import com.example.shine.feature.workspace.WorkspaceListViewModel
import com.example.shine.feature.workspace.api.WorkspaceListNavKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
object WorkspaceNavigationModule {

    @Provides
    @IntoSet
    fun provideWorkspaceEntry(): EntryProviderInstaller = entryProviderInstaller { _ ->
        entry<WorkspaceListNavKey> {
            val viewModel = hiltViewModel<WorkspaceListViewModel>()
            WorkspaceListRoute(viewModel = viewModel)
        }
    }
}
