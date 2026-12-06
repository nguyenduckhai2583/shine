package com.example.shine.core.navigation

import androidx.compose.runtime.mutableStateListOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.example.shine.core.model.AuthState
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppNavigatorTest {

    @Serializable
    private data object TestSignIn : UnauthenticatedNavKey

    @Serializable
    private data object TestWorkspaceList : SelectWorkspaceNavKey

    @Serializable
    private data object TestHome : AuthenticatedNavKey

    @Serializable
    private data object TestProfile : AuthenticatedNavKey

    @Serializable
    private data object TestMap : AuthenticatedNavKey

    @Serializable
    private data class TestDetail(val id: String) : AuthenticatedNavKey

    @Test
    fun resetTo_clearsStackAndSetsTarget() {
        val stack = mutableStateListOf<NavKey>(TestSignIn)
        val navStack = NavBackStack(stack)
        val navigator = AppNavigator(navStack, authState = { AuthState.Authenticated })

        navigator.resetTo(TestWorkspaceList)
        assertEquals(listOf(TestWorkspaceList), navigator.backStack)
        assertEquals(TestWorkspaceList, navigator.currentKey)

        navigator.resetTo(TestHome)
        assertEquals(listOf(TestHome), navigator.backStack)
        assertEquals(TestHome, navigator.currentKey)
    }

    @Test
    fun navigate_respectsTypedDomainRouteGuards() {
        val stack = mutableStateListOf<NavKey>(TestSignIn)
        val navStack = NavBackStack(stack)
        var authState: AuthState = AuthState.Unauthenticated
        val navigator = AppNavigator(navStack, authState = { authState })

        navigator.navigate(TestHome)
        assertEquals(listOf(TestSignIn), navigator.backStack)
        navigator.navigate(TestMap)
        assertEquals(listOf(TestSignIn), navigator.backStack)
        navigator.navigate(TestWorkspaceList)
        assertEquals(listOf(TestSignIn), navigator.backStack)

        authState = AuthState.SelectWorkspace
        navigator.navigate(TestHome)
        assertEquals(listOf(TestSignIn), navigator.backStack)
        navigator.navigate(TestMap)
        assertEquals(listOf(TestSignIn), navigator.backStack)

        authState = AuthState.Authenticated
        navigator.navigate(TestHome)
        assertEquals(listOf(TestSignIn, TestHome), navigator.backStack)
        navigator.navigate(TestProfile)
        assertEquals(listOf(TestSignIn, TestHome, TestProfile), navigator.backStack)
        navigator.navigate(TestMap)
        assertEquals(listOf(TestSignIn, TestHome, TestProfile, TestMap), navigator.backStack)
    }

    @Test
    fun pop_removesTopWhenMoreThanOne() {
        val stack = mutableStateListOf<NavKey>(TestHome, TestProfile)
        val navStack = NavBackStack(stack)
        val navigator = AppNavigator(navStack, authState = { AuthState.Authenticated })

        assertTrue(navigator.pop())
        assertEquals(listOf(TestHome), navigator.backStack)

        assertFalse(navigator.pop())
        assertEquals(listOf(TestHome), navigator.backStack)
    }

    @Test
    fun popUntil_popsBackToSpecifiedKey() {
        val stack = mutableStateListOf<NavKey>(TestHome, TestProfile, TestDetail("p-1"))
        val navStack = NavBackStack(stack)
        val navigator = AppNavigator(navStack, authState = { AuthState.Authenticated })

        navigator.popUntil(TestHome)
        assertEquals(listOf(TestHome), navigator.backStack)
    }

    @Test
    fun setBackStack_respectsAuthRouteGuardsAndReplacesStack() {
        val stack = mutableStateListOf<NavKey>(TestHome)
        val navStack = NavBackStack(stack)
        val navigator = AppNavigator(navStack, authState = { AuthState.Authenticated })

        navigator.setBackStack(listOf(TestHome, TestDetail("c-1")))
        assertEquals(listOf(TestHome, TestDetail("c-1")), navigator.backStack)

        navigator.setBackStack(listOf(TestSignIn, TestHome, TestProfile))
        assertEquals(listOf(TestHome, TestProfile), navigator.backStack)
    }

    @Test
    fun setBackStack_whenUnauthenticated_ignoresAuthenticatedKeys() {
        val stack = mutableStateListOf<NavKey>(TestSignIn)
        val navStack = NavBackStack(stack)
        val navigator = AppNavigator(navStack, authState = { AuthState.Unauthenticated })

        navigator.setBackStack(listOf(TestHome, TestDetail("c-1")))
        assertEquals(listOf(TestSignIn), navigator.backStack)

        navigator.setBackStack(listOf(TestSignIn))
        assertEquals(listOf(TestSignIn), navigator.backStack)
    }

    @Test
    fun setBackStack_whenSelectWorkspace_ignoresAuthenticatedKeys() {
        val stack = mutableStateListOf<NavKey>(TestWorkspaceList)
        val navStack = NavBackStack(stack)
        val navigator = AppNavigator(navStack, authState = { AuthState.SelectWorkspace })

        navigator.setBackStack(listOf(TestHome, TestDetail("c-1")))
        assertEquals(listOf(TestWorkspaceList), navigator.backStack)
    }

    @Test
    fun navigate_afterAuthTransitionToAuthenticated_allowsDetail() {
        val stack = mutableStateListOf<NavKey>(TestSignIn)
        val navStack = NavBackStack(stack)
        var currentAuth: AuthState = AuthState.Unauthenticated
        val navigator = AppNavigator(navStack, authState = { currentAuth })

        currentAuth = AuthState.SelectWorkspace
        navigator.resetTo(TestWorkspaceList)

        currentAuth = AuthState.Authenticated
        navigator.resetTo(TestHome)

        navigator.popUntil(TestHome)
        navigator.navigate(TestDetail("c-1"))
        assertEquals(listOf(TestHome, TestDetail("c-1")), navigator.backStack)
    }
}
