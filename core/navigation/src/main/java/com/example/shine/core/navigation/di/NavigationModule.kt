package com.example.shine.core.navigation.di

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.BackStackMatcher
import com.example.shine.core.navigation.EntryProviderInstaller
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds

@Module
@InstallIn(SingletonComponent::class)
abstract class NavigationModule {

    @Multibinds
    abstract fun bindEntryProviderInstallers(): Set<@JvmSuppressWildcards EntryProviderInstaller>

    @Multibinds
    abstract fun bindDeepLinkMatchers(): Set<@JvmSuppressWildcards BackStackMatcher<*, NavKey>>
}
