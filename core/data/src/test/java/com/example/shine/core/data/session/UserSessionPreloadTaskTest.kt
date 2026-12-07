package com.example.shine.core.data.session

import com.example.shine.core.testing.repository.FakeUserRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class UserSessionPreloadTaskTest {

    private val userRepository = FakeUserRepository()
    private val task = UserSessionPreloadTask(userRepository)

    @Test
    fun preload_fetchesProfileAndChatUsers() = runTest {
        task.preload("ws-1")

        assertEquals(1, userRepository.getProfileCalls)
        assertEquals(1, userRepository.getChatUsersCalls)
    }

    @Test
    fun preload_whenRepositoryFails_completesGracefully() = runTest {
        userRepository.nextError = RuntimeException("Network failure")

        task.preload("ws-1")

        assertEquals(1, userRepository.getProfileCalls)
        assertEquals(1, userRepository.getChatUsersCalls)
    }
}
