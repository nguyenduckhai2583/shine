package com.example.shine.core.data.socket

import com.example.shine.core.data.source.local.UserLocalDataSource
import com.example.shine.core.data.testdoubles.FakeUserDao
import com.example.shine.core.datastore.SessionManager
import com.example.shine.core.datastore.testSessionManager
import com.example.shine.core.model.Session
import com.example.shine.core.network.socket.model.ConvSocketMessage
import com.example.shine.core.network.socket.model.ConversationType
import com.example.shine.core.testing.repository.FakeChannelRepository
import com.example.shine.core.testing.repository.FakeDirectMessageRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ConversationSocketMediatorTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var sessionScope: CoroutineScope
    private lateinit var channelRepository: FakeChannelRepository
    private lateinit var directMessageRepository: FakeDirectMessageRepository
    private lateinit var sessionManager: SessionManager
    private lateinit var mediator: ConversationSocketMediator

    @Before
    fun setUp() {
        sessionScope = CoroutineScope(mainDispatcherRule.testDispatcher)
        channelRepository = FakeChannelRepository()
        directMessageRepository = FakeDirectMessageRepository()
        sessionManager = testSessionManager(
            scope = sessionScope,
            initialSession = Session(token = "token", workspaceId = "ws-1"),
        )

        mediator = ConversationSocketMediator(
            channelRepository = channelRepository,
            directMessageRepository = directMessageRepository,
            sessionManager = sessionManager,
            userLocalDataSource = UserLocalDataSource(FakeUserDao()),
            json = json,
        )
    }

    @After
    fun tearDown() {
        sessionScope.cancel()
    }

    @Test
    fun handleMessage_channelCreated_delegatesToChannelRepository() = runTest {
        val rawJson = """
            {
                "id": "ch_1",
                "name": "general",
                "is_private": false,
                "is_encrypted": false,
                "is_default": true
            }
        """.trimIndent()
        val socketMessage = ConvSocketMessage(
            type = ConversationType.CHANNEL,
            workspaceId = "ws-1",
            rawJson = json.parseToJsonElement(rawJson).jsonObject,
        )

        mediator.handleConversationCreated(socketMessage)

        val channels = channelRepository.getChannelsFlow("ws-1").first()
        assertEquals(1, channels.size)
        assertEquals("ch_1", channels[0].id)
    }

    @Test
    fun handleMessage_directCreated_delegatesToDirectMessageRepository() = runTest {
        val rawJson = """
            {
                "id": "dm_1",
                "members": [
                    {
                        "id": "u_other",
                        "firstName": "Alice"
                    }
                ]
            }
        """.trimIndent()
        val socketMessage = ConvSocketMessage(
            type = ConversationType.DIRECT,
            workspaceId = "ws-1",
            rawJson = json.parseToJsonElement(rawJson).jsonObject,
        )

        mediator.handleConversationCreated(socketMessage)

        val dms = directMessageRepository.getDirectMessagesFlow().first()
        assertEquals(1, dms.size)
        assertEquals("dm_1", dms[0].id)
    }
}
