package com.example.shine.core.data.testdoubles

import com.example.shine.core.network.UserApi
import com.example.shine.core.network.dto.DraftMediaRequest
import com.example.shine.core.network.dto.DraftMediaResponse
import com.example.shine.core.network.dto.FileDto
import com.example.shine.core.network.dto.PresignedPostDto
import com.example.shine.core.network.dto.UpdateUserRequest
import com.example.shine.core.network.dto.UserProfileDto

class FakeUserApi : UserApi {
    var profile: UserProfileDto? = null
    val chatUsers = mutableListOf<UserProfileDto>()
    var uploadUrl: String = ""
    var nextError: Throwable? = null

    private var nextDraftId = 1

    var lastWorkspaceId: String? = null
        private set

    override suspend fun getProfile(): UserProfileDto {
        nextError?.let { throw it }
        return profile ?: error("profile not set")
    }

    override suspend fun createAvatarDraft(request: DraftMediaRequest): DraftMediaResponse {
        nextError?.let { throw it }
        val draftId = "avatar-${nextDraftId++}"
        return DraftMediaResponse(
            id = draftId,
            name = request.name,
            path = "images/$draftId.png",
            presignedPost = PresignedPostDto(
                url = uploadUrl,
                fields = """{"x-amz-meta-id":"$draftId","bucket":"test-bucket"}""",
            ),
            presignedUrl = "https://cdn.example.com/$draftId.png",
        )
    }

    override suspend fun updateProfile(request: UpdateUserRequest): UserProfileDto {
        nextError?.let { throw it }
        val current = profile ?: error("profile not set")
        val updated = current.copy(
            email = request.email ?: current.email,
            firstName = request.firstName ?: current.firstName,
            lastName = request.lastName ?: current.lastName,
            avatarId = request.avatarId ?: current.avatarId,
            avatar = request.avatarId?.let {
                FileDto(signedUrl = "https://cdn.example.com/signed-$it.png")
            } ?: current.avatar,
        )
        profile = updated
        return updated
    }

    override suspend fun getChatUsers(workspaceId: String?): List<UserProfileDto> {
        lastWorkspaceId = workspaceId
        nextError?.let { throw it }
        return chatUsers.toList()
    }
}
