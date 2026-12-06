package com.example.shine.core.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

/**
 * Contributes Navigation 3 entries from a feature module into the root [EntryProviderScope].
 * Feature `:impl` modules bind implementations into `Set<EntryProviderInstaller>` via Hilt `@IntoSet`.
 */
fun interface EntryProviderInstaller {
    fun install(scope: EntryProviderScope<NavKey>, navigator: AppNavigator)
}

inline fun entryProviderInstaller(
    crossinline block: EntryProviderScope<NavKey>.(AppNavigator) -> Unit,
): EntryProviderInstaller = EntryProviderInstaller { scope, navigator ->
    scope.block(navigator)
}
