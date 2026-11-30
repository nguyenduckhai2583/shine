package com.example.shine.core.data.repository

import android.net.Uri
import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import com.example.shine.core.data.source.local.UserLocalDataSource
import com.example.shine.core.data.testdoubles.FakeContentUriResolver
import com.example.shine.core.data.testdoubles.FakeUserApi
import com.example.shine.core.data.testdoubles.FakeUserDao
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.model.Session
import com.example.shine.core.model.User
import com.example.shine.core.network.StorageUploader
import com.example.shine.core.network.dto.FileDto
import com.example.shine.core.network.dto.UserProfileDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock

class UserRepositoryImplTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var local: SessionLocalDataSource
    private lateinit var userApi: FakeUserApi
    private lateinit var userDao: FakeUserDao
    private lateinit var userLocalDataSource: UserLocalDataSource
    private lateinit var repository: UserRepositoryImpl

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        local = testSessionLocalDataSource(json = json)
        userApi = FakeUserApi().apply {
            uploadUrl = mockWebServer.url("/").toString()
        }
        userDao = FakeUserDao()
        userLocalDataSource = UserLocalDataSource(userDao)

        repository = UserRepositoryImpl(
            contentUriResolver = FakeContentUriResolver(),
            storageUploader = StorageUploader(OkHttpClient()),
            userApi = userApi,
            local = local,
            userLocalDataSource = userLocalDataSource,
            json = json,
        )
    }

    @After
    fun tearDown() {
        mockWebServer.close()
    }

    @Test
    fun updateAvatar_success_uploadsToS3UpdatesProfileAndPersistsLocally() = runTest {
        local.save(
            Session(
                token = "token",
                refreshToken = null,
                expireAt = null,
                user = User(
                    id = "user-1",
                    email = "user@example.com",
                    firstName = "John",
                    lastName = "Doe",
                ),
            ),
        )
        userApi.profile = UserProfileDto(
            id = "user-1",
            email = "user@example.com",
            firstName = "John",
            lastName = "Doe",
            avatarId = null,
        )

        // Mock S3 response (204 No Content)
        mockWebServer.enqueue(MockResponse(code = 204))

        val resultUser = repository.updateAvatar(mock(Uri::class.java)).getOrThrow()

        // Verify S3 request
        val recordedS3Request = mockWebServer.takeRequest()
        assertEquals("POST", recordedS3Request.method)
        val bodyContent = recordedS3Request.body?.utf8().orEmpty()
        assertNotNull(bodyContent)
        assertTrue(bodyContent.contains("avatar-1"))

        // Verify server profile state updated
        assertEquals("avatar-1", userApi.profile?.avatarId)
        assertEquals("John", userApi.profile?.firstName)

        // Verify result & local persistence
        assertEquals("https://cdn.example.com/signed-avatar-1.png", resultUser.avatarUrl)
        val updatedSession = local.session.first()
        assertEquals("https://cdn.example.com/signed-avatar-1.png", updatedSession?.user?.avatarUrl)
    }

    @Test
    fun updateAvatar_s3Fails_returnsFailure() = runTest {
        // S3 returns 403 Forbidden
        mockWebServer.enqueue(MockResponse(code = 403))

        val result = repository.updateAvatar(mock(Uri::class.java))
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AppException)
    }

    @Test
    fun getProfile_success_updatesLocalDataSourceAndReturnsUser() = runTest {
        local.save(
            Session(
                token = "token",
                user = User(
                    id = "user-1",
                    email = "old@example.com",
                    firstName = "Old",
                    lastName = "Name",
                ),
            ),
        )

        userApi.profile = UserProfileDto(
            id = "user-1",
            email = "new@example.com",
            firstName = "New",
            lastName = "Name",
            avatar = FileDto(signedUrl = "https://cdn.example.com/fresh-avatar.png"),
        )

        val result = repository.getProfile()
        assertTrue(result.isSuccess)

        val updatedLocalSession = local.session.first()
        assertEquals("new@example.com", updatedLocalSession?.user?.email)
        assertEquals("New", updatedLocalSession?.user?.firstName)
        assertEquals("https://cdn.example.com/fresh-avatar.png", updatedLocalSession?.user?.avatarUrl)
    }

    @Test
    fun getChatUsers_success_savesToLocalDataSource() = runTest {
        userApi.chatUsers.addAll(
            listOf(
                UserProfileDto(id = "user-1", email = "one@example.com", firstName = "User", lastName = "One"),
                UserProfileDto(id = "user-2", email = "two@example.com", firstName = "User", lastName = "Two"),
            ),
        )

        val result = repository.getChatUsers()
        assertTrue(result.isSuccess)

        val savedUsers = userDao.getUsers()
        assertEquals(2, savedUsers.size)
        assertEquals("user-1", savedUsers[0].id)
        assertEquals("user-2", savedUsers[1].id)
    }

    @Test
    fun getChatUsers_apiFails_returnsFailure() = runTest {
        userApi.nextError = AppException(AppErrorEnum.SERVER)

        val result = repository.getChatUsers()
        assertTrue(result.isFailure)
    }

    @Test
    fun getChatUsers_withWorkspaceId_passesWorkspaceIdToApi() = runTest {
        val result = repository.getChatUsers("ws-custom-123")
        assertTrue(result.isSuccess)
        assertEquals("ws-custom-123", userApi.lastWorkspaceId)
    }
}
