package com.example.shine.core.data.session

import com.example.shine.core.testing.repository.FakeUserRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionPreloaderTest {

    private val userRepository = FakeUserRepository()
    private val preloader = SessionPreloader(userRepository)

    @Test
    fun preloadIfNeeded_fetchesProfileAndChatUsersOnce() = runTest {
        preloader.preloadIfNeeded()
        preloader.preloadIfNeeded()

        assertEquals(1, userRepository.getProfileCalls)
        assertEquals(1, userRepository.getChatUsersCalls)
    }

    @Test
    fun reset_allowsPreloadingAgain() = runTest {
        preloader.preloadIfNeeded()
        preloader.reset()
        preloader.preloadIfNeeded()

        assertEquals(2, userRepository.getProfileCalls)
        assertEquals(2, userRepository.getChatUsersCalls)
    }

    @Test
    fun preloadIfNeeded_whenRepositoryFails_completesGracefullyAndMarksPreloaded() = runTest {
        userRepository.nextError = RuntimeException("Network failure")

        preloader.preloadIfNeeded()
        preloader.preloadIfNeeded()

        assertEquals(1, userRepository.getProfileCalls)
        assertEquals(1, userRepository.getChatUsersCalls)
    }
}
