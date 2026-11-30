package com.example.shine.ui.navigation

import android.content.Intent
import android.net.Uri
import app.cash.turbine.test
import com.example.shine.core.common.network.NetworkMonitor
import com.example.shine.core.data.session.SessionPreloader
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.datastore.SessionManager
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.datastore.testSessionManager
import com.example.shine.core.model.AuthState
import com.example.shine.core.model.Session
import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.repository.FakeUserRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.ui.navigation.deeplink.AppDeepLinkHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock

class AppViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var sessionScope: CoroutineScope
    private lateinit var sessionLocal: SessionLocalDataSource
    private lateinit var sessionManager: SessionManager
    private val userRepository = FakeUserRepository()
    private lateinit var sessionPreloader: SessionPreloader
    private val deepLinkHandler = mock(AppDeepLinkHandler::class.java)
    private val networkMonitor = FakeNetworkMonitor()

    @Before
    fun setUp() {
        sessionScope = CoroutineScope(mainDispatcherRule.testDispatcher)
        sessionLocal = testSessionLocalDataSource()
        sessionManager = testSessionManager(sessionScope, sessionLocalDataSource = sessionLocal)
        sessionPreloader = SessionPreloader(userRepository)
    }

    @After
    fun tearDown() {
        sessionScope.cancel()
    }

    @Test
    fun activeSession_fetchesUserProfileAndChatUsersOnLaunch() = runTest {
        sessionLocal.save(testSession(token = "jwt-token", workspaceId = "workspace-1"))

        val viewModel = AppViewModel(sessionManager, sessionPreloader, deepLinkHandler, networkMonitor)

        viewModel.authState.test {
            assertEquals(AuthState.Authenticated, awaitItem())
            assertEquals(1, userRepository.getProfileCalls)
            assertEquals(1, userRepository.getChatUsersCalls)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun unauthenticated_doesNotFetchUserProfileOrChatUsers() = runTest {
        val viewModel = AppViewModel(sessionManager, sessionPreloader, deepLinkHandler, networkMonitor)

        viewModel.authState.test {
            assertEquals(AuthState.Unauthenticated, awaitItem())
            assertEquals(0, userRepository.getProfileCalls)
            assertEquals(0, userRepository.getChatUsersCalls)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun fetchErrors_areCaughtGracefully() = runTest {
        userRepository.nextError = RuntimeException("Network error")
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))

        val viewModel = AppViewModel(sessionManager, sessionPreloader, deepLinkHandler, networkMonitor)

        viewModel.authState.test {
            assertEquals(AuthState.Authenticated, awaitItem())
            assertEquals(1, userRepository.getProfileCalls)
            assertEquals(1, userRepository.getChatUsersCalls)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun firstTimeSignIn_fetchesUserProfileAndChatUsers() = runTest {
        val viewModel = AppViewModel(sessionManager, sessionPreloader, deepLinkHandler, networkMonitor)

        viewModel.authState.test {
            assertEquals(AuthState.Unauthenticated, awaitItem())
            assertEquals(0, userRepository.getProfileCalls)
            assertEquals(0, userRepository.getChatUsersCalls)

            // User signs in with single workspace
            sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))

            assertEquals(AuthState.Authenticated, awaitItem())
            assertEquals(1, userRepository.getProfileCalls)
            assertEquals(1, userRepository.getChatUsersCalls)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun selectWorkspace_fetchesUserProfileAndChatUsersWhenWorkspaceSelected() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = null))

        val viewModel = AppViewModel(sessionManager, sessionPreloader, deepLinkHandler, networkMonitor)

        viewModel.authState.test {
            assertEquals(AuthState.SelectWorkspace, awaitItem())
            assertEquals(0, userRepository.getProfileCalls)
            assertEquals(0, userRepository.getChatUsersCalls)

            // User selects a workspace
            sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-2"))

            assertEquals(AuthState.Authenticated, awaitItem())
            assertEquals(1, userRepository.getProfileCalls)
            assertEquals(1, userRepository.getChatUsersCalls)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun selectWorkspace_doesNotResetSessionPreloader_butLogoutDoes() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))

        val viewModel = AppViewModel(sessionManager, sessionPreloader, deepLinkHandler, networkMonitor)

        viewModel.authState.test {
            assertEquals(AuthState.Authenticated, awaitItem())
            assertEquals(1, userRepository.getProfileCalls)

            // Switching to select workspace does not reset session preloader
            sessionLocal.save(Session(token = "jwt-token", workspaceId = null))
            assertEquals(AuthState.SelectWorkspace, awaitItem())

            sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-2"))
            assertEquals(AuthState.Authenticated, awaitItem())
            assertEquals(1, userRepository.getProfileCalls) // Still 1, not refetched

            // Logout resets session preloader
            sessionLocal.clear()
            assertEquals(AuthState.Unauthenticated, awaitItem())

            // Re-login fetches again
            sessionLocal.save(Session(token = "new-jwt-token", workspaceId = "ws-1"))
            assertEquals(AuthState.Authenticated, awaitItem())
            assertEquals(2, userRepository.getProfileCalls)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun handleIntent_profileShortcut_setsDeepLinkBackStack() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = AppViewModel(sessionManager, sessionPreloader, deepLinkHandler, networkMonitor)
        val intent = mock(Intent::class.java)
        `when`(deepLinkHandler.handleIntent(intent)).thenReturn(listOf(Home, Profile))

        viewModel.handleIntent(intent)

        assertEquals(listOf(Home, Profile), viewModel.deepLinkBackStack.value)
    }

    @Test
    fun handleIntent_nullIntent_doesNotSetDeepLinkBackStack() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = AppViewModel(sessionManager, sessionPreloader, deepLinkHandler, networkMonitor)

        viewModel.handleIntent(null)

        assertNull(viewModel.deepLinkBackStack.value)
    }

    @Test
    fun handleIntent_unhandledIntent_doesNotSetDeepLinkBackStack() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = AppViewModel(sessionManager, sessionPreloader, deepLinkHandler, networkMonitor)
        val intent = mock(Intent::class.java)
        `when`(deepLinkHandler.handleIntent(intent)).thenReturn(null)

        viewModel.handleIntent(intent)

        assertNull(viewModel.deepLinkBackStack.value)
    }

    @Test
    fun handleIntent_webUriChannel_setsChannelDetailBackStack() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = AppViewModel(sessionManager, sessionPreloader, deepLinkHandler, networkMonitor)
        val uri = mock(Uri::class.java)
        val intent = mock(Intent::class.java).apply {
            `when`(data).thenReturn(uri)
        }
        `when`(deepLinkHandler.handleIntent(intent)).thenReturn(listOf(Home, ChannelDetail("c1")))

        viewModel.handleIntent(intent)

        assertEquals(listOf(Home, ChannelDetail("c1")), viewModel.deepLinkBackStack.value)
    }

    @Test
    fun onDeepLinkConsumed_clearsDeepLinkBackStack() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = AppViewModel(sessionManager, sessionPreloader, deepLinkHandler, networkMonitor)
        val intent = mock(Intent::class.java)
        `when`(deepLinkHandler.handleIntent(intent)).thenReturn(listOf(Home, ChannelDetail("general")))

        viewModel.handleIntent(intent)
        assertEquals(listOf(Home, ChannelDetail("general")), viewModel.deepLinkBackStack.value)

        viewModel.onDeepLinkConsumed()
        assertNull(viewModel.deepLinkBackStack.value)
    }

    @Test
    fun isOffline_tracksNetworkStatus() = runTest {
        val viewModel = AppViewModel(sessionManager, sessionPreloader, deepLinkHandler, networkMonitor)
        viewModel.isOffline.test {
            assertFalse(awaitItem())

            networkMonitor.isOnlineFlow.value = false
            assertTrue(awaitItem())

            networkMonitor.isOnlineFlow.value = true
            assertFalse(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    private class FakeNetworkMonitor : NetworkMonitor {
        val isOnlineFlow = MutableStateFlow(true)
        override val isOnline: Flow<Boolean> = isOnlineFlow
    }
}
