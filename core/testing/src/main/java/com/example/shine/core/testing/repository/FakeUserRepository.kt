package com.example.shine.core.testing.repository

import android.net.Uri
import com.example.shine.core.data.repository.UserRepository
import com.example.shine.core.model.User
import com.example.shine.core.testing.data.testUser

class FakeUserRepository(
    initialUser: User = testUser(),
) : UserRepository {
    var currentUser: User = initialUser
        private set
    var nextError: Throwable? = null
    var onGetChatUsers: (() -> Unit)? = null

    private var nextAvatarId = 1

    var getProfileCalls: Int = 0
        private set
    var getChatUsersCalls: Int = 0
        private set
    var lastWorkspaceId: String? = null
        private set
    var lastUpdatedUri: Uri? = null
        private set

    override suspend fun getProfile(): Result<Unit> {
        getProfileCalls++
        return nextError?.let { Result.failure(it) } ?: Result.success(Unit)
    }

    override suspend fun getChatUsers(workspaceId: String?): Result<Unit> {
        getChatUsersCalls++
        lastWorkspaceId = workspaceId
        onGetChatUsers?.invoke()
        return nextError?.let { Result.failure(it) } ?: Result.success(Unit)
    }

    override suspend fun updateAvatar(uri: Uri): Result<User> {
        lastUpdatedUri = uri
        nextError?.let { return Result.failure(it) }
        currentUser = currentUser.copy(avatarUrl = "https://example.com/avatar-${nextAvatarId++}.jpg")
        return Result.success(currentUser)
    }

    override suspend fun clear() = Unit
}
