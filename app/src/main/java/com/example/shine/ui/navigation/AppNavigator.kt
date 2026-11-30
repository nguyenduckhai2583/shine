package com.example.shine.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.example.shine.core.model.AuthState

/**
 * Remembers an [AppNavigator] bound to [backStack] that always evaluates the latest [authState]
 * across recompositions instead of capturing a stale initial value.
 */
@Composable
fun rememberAppNavigator(
    backStack: NavBackStack<NavKey>,
    authState: AuthState,
): AppNavigator {
    val currentAuthState = rememberUpdatedState(authState)
    return remember(backStack) {
        AppNavigator(
            backStack = backStack,
            authState = { currentAuthState.value },
        )
    }
}

/**
 * State holder that encapsulates backstack operations with route protection guards.
 */
class AppNavigator(
    val backStack: NavBackStack<NavKey>,
    val authState: () -> AuthState,
) {
    val currentKey: NavKey?
        get() = backStack.lastOrNull()

    /**
     * Navigates to the specified [key] with route protection checks.
     */
    fun navigate(key: NavKey) {
        if (isKeyAllowed(key, authState())) {
            backStack.add(key)
        }
    }

    /**
     * Pops the top destination if backstack size > 1 (retaining the root destination).
     */
    fun pop(): Boolean {
        return backStack.size > 1 && backStack.removeLastOrNull() != null
    }

    /**
     * Clears the backstack and sets [key] as the sole destination.
     */
    fun resetTo(key: NavKey) {
        backStack.clear()
        backStack.add(key)
    }

    /**
     * Pops destinations until [key] is reached at the top.
     * If [key] does not exist in the stack, no operation is performed.
     */
    fun popUntil(key: NavKey) {
        if (key !in backStack) return
        while (backStack.isNotEmpty() && backStack.last() != key) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    /**
     * Replaces the current backstack with [keys], validating each key with route protection checks.
     */
    fun setBackStack(keys: List<NavKey>) {
        val currentAuth = authState()
        val validKeys = keys.filter { key -> isKeyAllowed(key, currentAuth) }
        if (validKeys.isNotEmpty()) {
            backStack.clear()
            backStack.addAll(validKeys)
        }
    }

    fun removeAll(predicate: (NavKey) -> Boolean) {
        backStack.removeAll(predicate)
    }

    private fun isKeyAllowed(key: NavKey, currentAuth: AuthState): Boolean = when (currentAuth) {
        AuthState.Authenticated -> key is AuthenticatedNavKey
        AuthState.SelectWorkspace -> key is SelectWorkspaceNavKey
        AuthState.Unauthenticated -> key is UnauthenticatedNavKey
        AuthState.Initializing -> false
    }
}
