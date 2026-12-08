package com.example.shine.core.data.repository

import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import com.example.shine.core.data.source.local.UserLocalDataSource
import com.example.shine.core.data.testdoubles.FakeChatApi
import com.example.shine.core.data.testdoubles.FakeDirectMessageDao
import com.example.shine.core.data.testdoubles.FakeUserDao
import com.example.shine.core.database.entity.DirectMessageEntity
import com.example.shine.core.database.entity.UserEntity
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.session.SessionManager
import com.example.shine.core.session.testSessionManager
import com.example.shine.core.model.DirectMessage
import com.example.shine.core.model.Session
import com.example.shine.core.model.User
import com.example.shine.core.network.dto.DirectMessageDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DirectMessageRepositoryImplTest {

    private lateinit var scope: CoroutineScope
    private lateinit var chatApi: FakeChatApi
    private lateinit var userDao: FakeUserDao
    private lateinit var directMessageDao: FakeDirectMessageDao
    private lateinit var sessionLocal: SessionLocalDataSource
    private lateinit var sessionManager: SessionManager
    private lateinit var repository: DirectMessageRepositoryImpl

    @Before
    fun setUp() {
        scope = CoroutineScope(UnconfinedTestDispatcher())
        chatApi = FakeChatApi()
        userDao = FakeUserDao()
        directMessageDao = FakeDirectMessageDao()
        sessionLocal = testSessionLocalDataSource(Session("token", user = User("me")))
        sessionManager = testSessionManager(scope, sessionLocalDataSource = sessionLocal)

        repository = DirectMessageRepositoryImpl(
            chatApi = chatApi,
            userLocalDataSource = UserLocalDataSource(userDao),
            sessionManager = sessionManager,
            directMessageDao = directMessageDao,
        )
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun getDirectMessages_success_mapsAndSavesToDao() = runTest {
        userDao.upsertUsers(listOf(UserEntity(id = "user-2", firstName = "Alice", lastName = "Smith")))
        chatApi.directMessages.addAll(
            listOf(
                DirectMessageDto(id = "dm-1", name = "Team Alpha", lastActivityAt = 100L),
                DirectMessageDto(id = "dm-2", recipientIds = listOf("user-2"), lastActivityAt = 200L),
            ),
        )

        val result = repository.getDirectMessages()
        assertTrue(result.isSuccess)

        val cached = directMessageDao.getDirectMessages()
        assertEquals(2, cached.size)
        // sorted descending by lastActivityAt
        assertEquals("dm-2", cached[0].id)
        assertEquals("Alice Smith", cached[0].name)
        assertEquals("dm-1", cached[1].id)
    }

    @Test
    fun getDirectMessages_apiFails_returnsFailure() = runTest {
        sessionLocal.clear()
        chatApi.nextError = AppException(AppErrorEnum.NO_INTERNET)

        val result = repository.getDirectMessages()
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AppException)
    }

    @Test
    fun getDirectMessageFlow_observesSpecificMessage() = runTest {
        directMessageDao.upsertDirectMessage(
            DirectMessageEntity(id = "dm-1", name = "Team Alpha", lastActivityAt = 100L),
        )

        val message = repository.getDirectMessageFlow("dm-1").first()
        assertEquals("dm-1", message?.id)
        assertEquals("Team Alpha", message?.name)

        val notFound = repository.getDirectMessageFlow("dm-unknown").first()
        assertNull(notFound)
    }

    @Test
    fun onDirectMessageCreated_upsertsToDao() = runTest {
        val newDm = DirectMessage(id = "dm-3", name = "Direct Chat", lastActivityAt = 300L)
        repository.onDirectMessageCreated(newDm)

        val saved = directMessageDao.getDirectMessage("dm-3")
        assertEquals("dm-3", saved?.id)
        assertEquals("Direct Chat", saved?.name)
    }

    @Test
    fun clear_clearsDao() = runTest {
        directMessageDao.upsertDirectMessage(
            DirectMessageEntity(id = "1", name = "DM", lastActivityAt = 10L),
        )
        repository.clear()
        assertTrue(directMessageDao.getDirectMessages().isEmpty())
    }
}
