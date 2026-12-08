package com.example.shine.core.network.socket

import com.example.shine.core.common.network.NetworkMonitor
import com.example.shine.core.common.util.AppLifecycleMonitor
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.model.ConversationType
import com.example.shine.core.model.Session
import com.example.shine.core.model.User
import com.example.shine.core.network.socket.event.ConversationCreatedEvent
import com.example.shine.core.network.socket.event.SocketEvent
import com.example.shine.core.network.socket.model.ConvSocketMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SocketLifecycleManagerTest {

    private class FakeSocketService : SocketService {
        var lastToken: String? = null
        var lastUserId: String? = null
        var lastWorkspaceId: String? = null
        var disconnectCalled = false
        var reconnectCalled = false
        var lastJoinedWorkspaceRoom: String? = null

        val mutableConnectionState = MutableStateFlow(SocketConnectionState.Disconnected)
        override val connectionState: StateFlow<SocketConnectionState> = mutableConnectionState

        val eventsFlow = MutableSharedFlow<SocketEvent>(extraBufferCapacity = 16)
        override val events: Flow<SocketEvent> = eventsFlow
        override val isJoinedRoom: Boolean = false
        override var joinedWorkspaceId: String? = null

        override fun connectToRoom(token: String, userId: String?, workspaceId: String?) {
            lastToken = token
            lastUserId = userId
            lastWorkspaceId = workspaceId
        }

        override fun switchTo(token: String, userId: String?, workspaceId: String?) {}

        override fun joinWorkspaceRoom(workspaceId: String) {
            lastJoinedWorkspaceRoom = workspaceId
            joinedWorkspaceId = workspaceId
        }

        override fun leaveWorkspaceRoom(workspaceId: String) {}
        override fun leftRoom() {}

        override fun disconnect() {
            disconnectCalled = true
            mutableConnectionState.value = SocketConnectionState.Disconnected
        }

        override fun emit(event: String, payload: Map<String, Any?>?) {}

        override fun reconnect(token: String, userId: String?, workspaceId: String?) {
            reconnectCalled = true
            lastToken = token
            lastUserId = userId
            lastWorkspaceId = workspaceId
        }
    }

    private class FakeSocketMediator : SocketMediator {
        val handledEvents = mutableListOf<SocketEvent>()

        override suspend fun handleEvent(event: SocketEvent) {
            handledEvents += event
        }
    }

    private lateinit var sessionLocal: SessionLocalDataSource
    private lateinit var socketService: FakeSocketService
    private lateinit var mediator: FakeSocketMediator
    private val isInForegroundFlow = MutableStateFlow(true)
    private val isOnlineFlow = MutableStateFlow(true)

    private val appLifecycleMonitor = object : AppLifecycleMonitor {
        override val isInForeground: Flow<Boolean> = isInForegroundFlow
    }

    private val networkMonitor = object : NetworkMonitor {
        override val isOnline: Flow<Boolean> = isOnlineFlow
    }

    @Before
    fun setUp() {
        sessionLocal = testSessionLocalDataSource()
        socketService = FakeSocketService()
        mediator = FakeSocketMediator()
        isInForegroundFlow.value = true
        isOnlineFlow.value = true
    }

    @Test
    fun validSessionForegroundAndOnline_whenStarted_reconnectsSocket() = runTest {
        val manager = createManager()
        manager.start()

        sessionLocal.save(
            Session(
                token = "token-abc",
                user = User(id = "user-123"),
                workspaceId = "ws-456",
            ),
        )
        advanceUntilIdle()

        assertTrue(socketService.reconnectCalled)
        assertEquals("token-abc", socketService.lastToken)
        assertEquals("user-123", socketService.lastUserId)
        assertEquals("ws-456", socketService.lastWorkspaceId)

        manager.stop()
    }

    @Test
    fun socketEvent_whenEmitted_dispatchesToMediators() = runTest {
        val manager = createManager()
        manager.start()

        val sampleEvent = ConversationCreatedEvent(
            ConvSocketMessage(
                type = ConversationType.CHANNEL,
                workspaceId = "ws-1",
                rawJson = JsonObject(emptyMap()),
            ),
        )

        socketService.eventsFlow.emit(sampleEvent)
        advanceUntilIdle()

        assertEquals(listOf(sampleEvent), mediator.handledEvents)

        manager.stop()
    }

    @Test
    fun appLifecycle_whenBackgroundedAndForegrounded_disconnectsAndReconnectsSocket() = runTest {
        val manager = createManager()
        manager.start()

        sessionLocal.save(
            Session(
                token = "token-abc",
                user = User(id = "user-123"),
                workspaceId = "ws-456",
            ),
        )
        advanceUntilIdle()

        socketService.disconnectCalled = false

        isInForegroundFlow.value = false
        advanceUntilIdle()
        assertTrue(socketService.disconnectCalled)

        socketService.reconnectCalled = false
        isInForegroundFlow.value = true
        advanceUntilIdle()
        assertTrue(socketService.reconnectCalled)

        manager.stop()
    }

    @Test
    fun networkStatus_whenOfflineAndRestored_disconnectsAndReconnectsSocket() = runTest {
        val manager = createManager()
        manager.start()

        sessionLocal.save(
            Session(
                token = "token-abc",
                user = User(id = "user-123"),
                workspaceId = "ws-456",
            ),
        )
        advanceUntilIdle()

        socketService.disconnectCalled = false

        isOnlineFlow.value = false
        advanceUntilIdle()
        assertTrue(socketService.disconnectCalled)

        socketService.reconnectCalled = false
        isOnlineFlow.value = true
        advanceUntilIdle()
        assertTrue(socketService.reconnectCalled)

        manager.stop()
    }

    @Test
    fun activeSession_whenWorkspaceSwitched_reconnectsWithNewWorkspace() = runTest {
        val manager = createManager()
        manager.start()

        sessionLocal.save(
            Session(
                token = "token-abc",
                user = User(id = "user-123"),
                workspaceId = "ws-1",
            ),
        )
        advanceUntilIdle()

        socketService.reconnectCalled = false

        sessionLocal.save(
            Session(
                token = "token-abc",
                user = User(id = "user-123"),
                workspaceId = "ws-2",
            ),
        )
        advanceUntilIdle()

        assertTrue(socketService.reconnectCalled)
        assertEquals("ws-2", socketService.lastWorkspaceId)

        manager.stop()
    }

    @Test
    fun emptySession_whenStarted_disconnectsSocket() = runTest {
        val manager = createManager()
        manager.start()

        sessionLocal.clear()
        advanceUntilIdle()

        assertTrue(socketService.disconnectCalled)

        manager.stop()
    }

    private fun TestScope.createManager() = SocketLifecycleManager(
        sessionLocalDataSource = sessionLocal,
        appLifecycleMonitor = appLifecycleMonitor,
        networkMonitor = networkMonitor,
        socketService = socketService,
        mediators = setOf(mediator),
        scope = this,
        ioDispatcher = UnconfinedTestDispatcher(testScheduler),
    )
}
