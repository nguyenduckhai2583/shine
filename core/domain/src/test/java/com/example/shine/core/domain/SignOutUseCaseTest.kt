package com.example.shine.core.domain

import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.repository.FakeAuthRepository
import com.example.shine.core.testing.repository.FakeNotificationRepository
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class SignOutUseCaseTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authRepository: FakeAuthRepository
    private lateinit var notificationRepository: FakeNotificationRepository
    private lateinit var useCase: SignOutUseCaseImpl

    @Before
    fun setUp() {
        authRepository = FakeAuthRepository(initialSession = testSession())
        notificationRepository = FakeNotificationRepository()
        useCase = SignOutUseCaseImpl(
            authRepository = authRepository,
            notificationRepository = notificationRepository,
            ioDispatcher = testDispatcher,
        )
    }

    @Test
    fun invoke_deletesFcmTokenAndDelegatesSignOutToAuthRepository() = runTest(testDispatcher) {
        useCase()
        assertEquals(1, notificationRepository.deleteCurrentTokenCallCount)
        assertNull(authRepository.session.value)
    }
}
