package com.example.shine.feature.auth.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.feature.auth.SignInRoute
import com.example.shine.feature.auth.SignInViewModel
import com.example.shine.feature.auth.api.SignInNavKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
object AuthNavigationModule {

    @Provides
    @IntoSet
    fun provideAuthEntry(): EntryProviderInstaller = entryProviderInstaller { _ ->
        entry<SignInNavKey> {
            val viewModel = hiltViewModel<SignInViewModel>()
            SignInRoute(viewModel = viewModel)
        }
    }
}
