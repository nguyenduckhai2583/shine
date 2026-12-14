package com.example.shine.ui.navigation

import android.content.Intent
import com.example.shine.core.common.network.NetworkMonitor
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.model.AuthState
import com.example.shine.core.model.Session
import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.core.session.FakeSessionPreloader
import com.example.shine.core.session.SessionManager
import com.example.shine.core.session.testSessionManager
import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.repository.FakeThemeRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.feature.channel.api.ChannelDetailNavKey
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.profile.api.ProfileNavKey
import com.example.shine.feature.share.api.ShareNavKey
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var sessionScope: CoroutineScope
    private lateinit var sessionLocal: SessionLocalDataSource
    private lateinit var sessionManager: SessionManager
    private val sessionPreloader = FakeSessionPreloader()
    private val deepLinkHandler = mock(AppDeepLinkHandler::class.java)
    private val networkMonitor = FakeNetworkMonitor()
    private val themeRepository = FakeThemeRepository()

    @Before
    fun setUp() {
        sessionScope = CoroutineScope(mainDispatcherRule.testDispatcher)
        sessionLocal = testSessionLocalDataSource()
        sessionManager = testSessionManager(sessionScope, sessionLocalDataSource = sessionLocal)
    }

    @After
    fun tearDown() {
        sessionScope.cancel()
    }

    private fun createViewModel() = AppViewModel(
        sessionManager = sessionManager,
        sessionPreloader = sessionPreloader,
        deepLinkHandler = deepLinkHandler,
        networkMonitor = networkMonitor,
        themeRepository = themeRepository,
        entryProviderInstallers = emptySet(),
    )

    @Test
    fun activeSession_onLaunch_preloadsWorkspaceAndBecomesAuthenticated() = runTest {
        sessionLocal.save(testSession(token = "jwt-token", workspaceId = "workspace-1"))

        val viewModel = createViewModel()

        assertEquals(AuthState.Authenticated, viewModel.authState.value)
        assertEquals(listOf("workspace-1"), sessionPreloader.preloadedWorkspaceIds)
    }

    @Test
    fun unauthenticatedSession_onLaunch_resetsPreloaderWithoutPreloading() = runTest {
        val viewModel = createViewModel()

        assertEquals(AuthState.Unauthenticated, viewModel.authState.value)
        assertTrue(sessionPreloader.preloadedWorkspaceIds.isEmpty())
        assertEquals(1, sessionPreloader.resetCalls)
    }

    @Test
    fun unauthenticatedUser_whenSigningInWithWorkspace_preloadsWorkspace() = runTest {
        val viewModel = createViewModel()
        assertEquals(AuthState.Unauthenticated, viewModel.authState.value)
        assertTrue(sessionPreloader.preloadedWorkspaceIds.isEmpty())

        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))

        assertEquals(AuthState.Authenticated, viewModel.authState.value)
        assertEquals(listOf("ws-1"), sessionPreloader.preloadedWorkspaceIds)
    }

    @Test
    fun sessionWithoutWorkspace_whenWorkspaceSelected_preloadsSelectedWorkspace() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = null))

        val viewModel = createViewModel()
        assertEquals(AuthState.SelectWorkspace, viewModel.authState.value)
        assertTrue(sessionPreloader.preloadedWorkspaceIds.isEmpty())

        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-2"))

        assertEquals(AuthState.Authenticated, viewModel.authState.value)
        assertEquals(listOf("ws-2"), sessionPreloader.preloadedWorkspaceIds)
    }

    @Test
    fun authenticatedSession_whenSignedOut_resetsPreloaderAndRequestsPreloadOnNextSignIn() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = createViewModel()
        assertEquals(AuthState.Authenticated, viewModel.authState.value)

        sessionLocal.clear()
        assertEquals(AuthState.Unauthenticated, viewModel.authState.value)
        assertEquals(1, sessionPreloader.resetCalls)

        sessionLocal.save(Session(token = "new-jwt-token", workspaceId = "ws-1"))
        assertEquals(AuthState.Authenticated, viewModel.authState.value)
        assertEquals(listOf("ws-1", "ws-1"), sessionPreloader.preloadedWorkspaceIds)
    }

    @Test
    fun coldStartAuthenticated_whilePreloadPending_holdsInitializingState() = runTest {
        val preloadGate = CompletableDeferred<Unit>()
        sessionPreloader.onPreload = { preloadGate.await() }
        sessionLocal.save(testSession(token = "jwt-token", workspaceId = "workspace-1"))

        val viewModel = createViewModel()

        assertEquals(listOf("workspace-1"), sessionPreloader.preloadedWorkspaceIds)
        assertEquals(AuthState.Initializing, viewModel.authState.value)

        preloadGate.complete(Unit)

        assertEquals(AuthState.Authenticated, viewModel.authState.value)
    }

    @Test
    fun selectWorkspace_whilePreloadPending_holdsSelectWorkspaceState() = runTest {
        val preloadGate = CompletableDeferred<Unit>()
        sessionPreloader.onPreload = { preloadGate.await() }
        sessionLocal.save(Session(token = "jwt-token", workspaceId = null))

        val viewModel = createViewModel()
        assertEquals(AuthState.SelectWorkspace, viewModel.authState.value)

        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-2"))
        assertEquals(listOf("ws-2"), sessionPreloader.preloadedWorkspaceIds)
        assertEquals(AuthState.SelectWorkspace, viewModel.authState.value)

        preloadGate.complete(Unit)

        assertEquals(AuthState.Authenticated, viewModel.authState.value)
    }

    @Test
    fun matchedIntent_whenHandled_setsReplaceDeepLinkResult() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = createViewModel()
        val intent = mock(Intent::class.java)
        val expected = DeepLinkResult.Replace(listOf(HomeNavKey, ProfileNavKey))
        `when`(deepLinkHandler.handleIntent(intent)).thenReturn(expected)

        viewModel.handleIntent(intent)

        assertEquals(expected, viewModel.deepLinkResult.value)
    }

    @Test
    fun nullIntent_whenHandled_leavesDeepLinkResultNull() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = createViewModel()

        viewModel.handleIntent(null)

        assertNull(viewModel.deepLinkResult.value)
    }

    @Test
    fun unhandledIntent_whenHandled_leavesDeepLinkResultNull() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = createViewModel()
        val intent = mock(Intent::class.java)
        `when`(deepLinkHandler.handleIntent(intent)).thenReturn(null)

        viewModel.handleIntent(intent)

        assertNull(viewModel.deepLinkResult.value)
    }

    @Test
    fun shareIntent_whenHandled_setsPushDeepLinkResult() = runTest {
        sessionLocal.save(Session(token = "jwt-token", workspaceId = "ws-1"))
        val viewModel = createViewModel()
        val intent = mock(Intent::class.java)
        val expected = DeepLinkResult.Push(listOf(ShareNavKey(listOf("content://media/external/images/1"))))
        `when`(deepLinkHandler.handleIntent(intent)).thenReturn(expected)

        viewModel.handleIntent(intent)

        assertEquals(expected, viewModel.deepLinkResult.value)
    }

    @Test
    fun deepLinkResult_whenConsumed_clearsState() = runTest {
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
    fun networkStatus_whenToggled_updatesIsOffline() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.isOffline.collect() }

        assertFalse(viewModel.isOffline.value)

        networkMonitor.isOnlineFlow.value = false
        assertTrue(viewModel.isOffline.value)

        networkMonitor.isOnlineFlow.value = true
        assertFalse(viewModel.isOffline.value)
    }

    private class FakeNetworkMonitor : NetworkMonitor {
        val isOnlineFlow = MutableStateFlow(true)
        override val isOnline: Flow<Boolean> = isOnlineFlow
    }
}
