package com.example.shine.core.data.session

import com.example.shine.core.data.repository.UserRepository
import com.example.shine.core.session.SessionPreloadTask
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserSessionPreloadTask @Inject constructor(
    private val userRepository: UserRepository,
) : SessionPreloadTask {

    override suspend fun preload(workspaceId: String) {
        supervisorScope {
            awaitAll(
                async { runCatching { userRepository.getProfile() } },
                async { runCatching { userRepository.getChatUsers() } },
            )
        }
    }
}
