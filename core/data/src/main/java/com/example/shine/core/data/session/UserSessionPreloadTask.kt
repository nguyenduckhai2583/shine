package com.example.shine.core.data.session

import com.example.shine.core.data.repository.UserRepository
import com.example.shine.core.session.SessionPreloadTask
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserSessionPreloadTask @Inject constructor(
    private val userRepository: UserRepository,
) : SessionPreloadTask {

    override suspend fun preload(workspaceId: String) {
        coroutineScope {
            launch { userRepository.getProfile() }
            launch { userRepository.getChatUsers() }
        }
    }
}
