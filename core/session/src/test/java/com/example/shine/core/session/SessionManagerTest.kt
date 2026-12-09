package com.example.shine.core.session

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.example.shine.core.datastore.FakeCryptoManager
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.model.AuthState
import com.example.shine.core.model.Session
import com.example.shine.core.model.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionManagerTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var testScope: CoroutineScope
    private lateinit var sessionLocal: SessionLocalDataSource
    private lateinit var sessionManager: SessionManager

    @Before
    fun setUp() {
        testScope = CoroutineScope(testDispatcher)
        sessionLocal = testSessionLocalDataSource()
        sessionManager = testSessionManager(testScope, sessionLocalDataSource = sessionLocal)
    }

    @After
    fun tearDown() {
        testScope.cancel()
    }

    @Test
    fun nullSession_emitsUnauthenticated() = runTest(testDispatcher) {
        sessionLocal.clear()
        assertEquals(AuthState.Unauthenticated, sessionManager.authState.value)
    }

    @Test
    fun sessionWithoutWorkspace_emitsSelectWorkspace() = runTest(testDispatcher) {
        sessionLocal.save(Session(token = "token-1", workspaceId = null))
        assertEquals(AuthState.SelectWorkspace, sessionManager.authState.value)
    }

    @Test
    fun sessionWithWorkspace_emitsAuthenticated() = runTest(testDispatcher) {
        sessionLocal.save(Session(token = "token-1", workspaceId = "ws-1"))
        assertEquals(AuthState.Authenticated, sessionManager.authState.value)
    }

    @Test
    fun workspaceId_reflectsSessionWorkspace() = runTest(testDispatcher) {
        sessionLocal.save(Session(token = "t1", workspaceId = "ws-1"))
        assertEquals("ws-1", sessionManager.workspaceId.first())

        sessionLocal.setWorkspaceId("ws-2")
        assertEquals("ws-2", sessionManager.workspaceId.first())
    }

    @Test
    fun suspendGetters_returnCorrectValuesFromInMemoryState() = runTest(testDispatcher) {
        val user = User("u1", "u@example.com", "John", "Doe")
        sessionLocal.save(Session(token = "tok-123", workspaceId = "ws-99", user = user))

        assertEquals("tok-123", sessionManager.currentToken())
        assertEquals("ws-99", sessionManager.currentWorkspaceId())
        assertEquals("u1", sessionManager.currentUserId())
        assertEquals("tok-123", sessionManager.getSession()?.token)
    }

    @Test
    fun getSession_awaitsInitialLoad_andCachesNullWithoutReReadingDataStore() = runTest(testDispatcher) {
        val dataEmissions = MutableStateFlow<Preferences?>(null)
        var collectionsCount = 0
        val gatedDataStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = dataEmissions
                .filterNotNull()
                .onStart { collectionsCount++ }

            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                val next = transform(dataEmissions.value ?: emptyPreferences())
                dataEmissions.value = next
                return next
            }
        }
        val gatedLocal = SessionLocalDataSource(
            dataStore = gatedDataStore,
            json = Json { ignoreUnknownKeys = true },
            cryptoManager = FakeCryptoManager(),
        )
        val manager = testSessionManager(testScope, sessionLocalDataSource = gatedLocal)

        assertEquals(AuthState.Initializing, manager.authState.value)

        val pendingSession = async { manager.getSession() }
        assertFalse(pendingSession.isCompleted)

        dataEmissions.value = emptyPreferences()
        assertTrue(pendingSession.isCompleted)
        assertNull(pendingSession.await())
        assertEquals(AuthState.Unauthenticated, manager.authState.value)

        // Subsequent calls hit the Loaded(null) cache without re-subscribing to DataStore
        assertNull(manager.getSession())
        assertNull(manager.currentToken())
        assertEquals(1, collectionsCount)
    }
}
