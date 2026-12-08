package com.example.shine.ui.navigation

import android.content.Intent
import android.net.Uri
import app.cash.turbine.test
import com.example.shine.core.common.network.NetworkMonitor
import com.example.shine.core.data.session.UserSessionPreloadTask
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.session.SessionManager
import com.example.shine.core.session.SessionPreloadTask
import com.example.shine.core.session.SessionPreloader
import com.example.shine.core.session.testSessionManager
import com.example.shine.core.model.AuthState
import com.example.shine.core.model.Session
import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.repository.FakeUserRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.feature.channel.api.ChannelDetailNavKey
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.profile.api.ProfileNavKey
import com.example.shine.feature.share.api.ShareNavKey
import kotlinx.coroutines.CompletableDeferred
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
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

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
        sessionPreloader = SessionPreloader(
            tasks = setOf(UserSessionPreloadTask(userRepository)),
            scope = sessionScope,
        )
    }

    @After
    fun tearDown() {
        sessionScope.cancel()
    }

    private fun createViewModel(
        preloader: SessionPreloader = sessionPreloader,
    ) = AppViewModel(
        sessionManager = sessionManager,
        sessionPreloader = preloader,
        deepLinkHandler = deepLinkHandler,
        networkMonitor = networkMonitor,
        entryProviderInstallers = emptySet(),
    )

    @Test
    fun activeSession_fetchesUserProfileAndChatUsersOnLaunch() = runTest {
        sessionLocal.save(testSession(token = "jwt-token", workspaceId = "workspace-1"))

        val viewModel = createViewModel()

        viewModel.authState.test {
            assertEquals(AuthState.Authenticated, awaitItem())
            assertEquals(1, userRepository.getProfileCalls)
            assertEquals(1, userRepository.getChatUsersCalls)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun unauthenticated_doesNotFetchUserProfileOrChatUsers() = runTest {
        val viewModel = createViewModel()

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

        val viewModel = createViewModel()

        viewModel.authState.test {
            assertEquals(AuthState.Authenticated, awaitItem())
            assertEquals(1, userRepository.getProfileCalls)
            assertEquals(1, userRepository.getChatUsersCalls)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun firstTimeSignIn_fetchesUserProfileAndChatUsers() = runTest {
        val viewModel = createViewModel()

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

        val viewModel = createViewModel()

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

        val viewModel = createViewModel()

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
    fun coldStartAuthenticated_holdsInitializingUntilAwaitedPreloadCompletes_andDoesNotAwaitFireAndForget() = runTest {
        val awaitedGate = CompletableDeferred<Unit>()
        val bgGate = CompletableDeferred<Unit>()
        var awaitedStarted = false
        var bgStarted = false
        val awaitedTask = object : SessionPreloadTask {
            override suspend fun preload(workspaceId: String) {
                awaitedStarted = true
                awaitedGate.await()
            }
        }
        val bgTask = object : SessionPreloadTask {
            override val awaitCompletion: Boolean = false
            override suspend fun preload(workspaceId: String) {
                bgStarted = true
                bgGate.await()
            }
        }
        val gatedPreloader = SessionPreloader(tasks = setOf(awaitedTask, bgTask), scope = sessionScope)
        sessionLocal.save(testSession(token = "jwt-token", workspaceId = "workspace-1"))

        val viewModel = createViewModel(preloader = gatedPreloader)

        assertTrue(awaitedStarted)
        assertTrue(bgStarted)
        assertEquals(AuthState.Initializing, viewModel.authState.value)

        awaitedGate.complete(Unit)

        assertEquals(AuthState.Authenticated, viewModel.authState.value)
        assertFalse(bgGate.isCompleted)
        bgGate.complete(Unit)
    }

    @Test
    fun selectWorkspace_holdsSelectWorkspaceUntilAwaitedPreloadCompletes() = runTest {
        val awaitedGate = CompletableDeferred<Unit>()
        var awaitedStarted = false
        val awaitedTask = object : SessionPreloadTask {
            override suspend fun preload(workspaceId: String) {
                awaitedStarted = true
                awaitedGate.await()
            }
        }
        val gatedPreloader = SessionPreloader(tasks = setOf(awaitedTask), scope = sessionScope)
        sessionLocal.save(Session(token = "jwt-token", workspaceId = null))

        val viewModel = createViewModel(preloader = gatedPreloader)
        assertEquals(AuthState.SelectWorkspace, viewModel.authState.value)

        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-2"))
        assertTrue(awaitedStarted)
        assertEquals(AuthState.SelectWorkspace, viewModel.authState.value)

        awaitedGate.complete(Unit)
        assertEquals(AuthState.Authenticated, viewModel.authState.value)
    }

    @Test
    fun handleIntent_profileShortcut_setsReplaceResult() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = createViewModel()
        val intent = mock(Intent::class.java)
        val expected = DeepLinkResult.Replace(listOf(HomeNavKey, ProfileNavKey))
        `when`(deepLinkHandler.handleIntent(intent)).thenReturn(expected)

        viewModel.handleIntent(intent)

        assertEquals(expected, viewModel.deepLinkResult.value)
    }

    @Test
    fun handleIntent_nullIntent_doesNotSetDeepLinkResult() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = createViewModel()

        viewModel.handleIntent(null)

        assertNull(viewModel.deepLinkResult.value)
    }

    @Test
    fun handleIntent_unhandledIntent_doesNotSetDeepLinkResult() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = createViewModel()
        val intent = mock(Intent::class.java)
        `when`(deepLinkHandler.handleIntent(intent)).thenReturn(null)

        viewModel.handleIntent(intent)

        assertNull(viewModel.deepLinkResult.value)
    }

    @Test
    fun handleIntent_webUriChannel_setsReplaceResult() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = createViewModel()
        val uri = mock(Uri::class.java)
        val intent = mock(Intent::class.java).apply {
            `when`(data).thenReturn(uri)
        }
        val expected = DeepLinkResult.Replace(listOf(HomeNavKey, ChannelDetailNavKey("c1")))
        `when`(deepLinkHandler.handleIntent(intent)).thenReturn(expected)

        viewModel.handleIntent(intent)

        assertEquals(expected, viewModel.deepLinkResult.value)
    }

    @Test
    fun handleIntent_shareImage_setsPushResult() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = createViewModel()
        val intent = mock(Intent::class.java)
        val expected = DeepLinkResult.Push(listOf(ShareNavKey(listOf("content://media/external/images/1"))))
        `when`(deepLinkHandler.handleIntent(intent)).thenReturn(expected)

        viewModel.handleIntent(intent)

        assertEquals(expected, viewModel.deepLinkResult.value)
    }

    @Test
    fun onDeepLinkConsumed_clearsDeepLinkResult() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = createViewModel()
        val intent = mock(Intent::class.java)
        val expected = DeepLinkResult.Replace(listOf(HomeNavKey, ChannelDetailNavKey("general")))
        `when`(deepLinkHandler.handleIntent(intent)).thenReturn(expected)

        viewModel.handleIntent(intent)
        assertEquals(expected, viewModel.deepLinkResult.value)

        viewModel.onDeepLinkConsumed()
        assertNull(viewModel.deepLinkResult.value)
    }

    @Test
    fun isOffline_tracksNetworkStatus() = runTest {
        val viewModel = createViewModel()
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
