package com.example.shine.core.network.dto

import com.example.shine.core.model.ConversationType
import com.example.shine.core.model.DirectMessage
import kotlinx.serialization.Serializable

@Serializable
data class DirectMessageDto(
    val id: String,
    val name: String? = null,
    val type: ConversationType = ConversationType.DIRECT,
    val recipientIds: List<String>? = null,
    val lastActivityAt: Long? = null,
    val createdAt: Long? = null,
    val members: List<DirectMessageMemberDto>? = null,
)

@Serializable
data class DirectMessageMemberDto(
    val id: String,
    val email: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
)

fun DirectMessageDto.resolveDisplayName(
    currentUserId: String? = null,
    chatUsersMap: Map<String, String> = emptyMap(),
): String = when {
    !name.isNullOrBlank() -> name

    !members.isNullOrEmpty() -> {
        val otherMembers = members.filter { it.id != currentUserId }
        val membersToUse = otherMembers.ifEmpty { members }
        val names = membersToUse.mapNotNull { member ->
            val full = listOfNotNull(member.firstName, member.lastName).joinToString(" ").trim()
            full.ifEmpty { member.email }
        }
        if (names.isNotEmpty()) names.joinToString(", ") else "Direct Message"
    }

    !recipientIds.isNullOrEmpty() -> {
        val otherIds = recipientIds.filter { it != currentUserId }
        val idsToUse = otherIds.ifEmpty { recipientIds }
        val names = idsToUse.mapNotNull { chatUsersMap[it]?.takeIf { name -> name.isNotBlank() } }
        if (names.isNotEmpty()) names.joinToString(", ") else "Direct Message"
    }

    else -> "Direct Message"
}

fun DirectMessageDto.toDomain(
    currentUserId: String? = null,
    chatUsersMap: Map<String, String> = emptyMap(),
): DirectMessage = DirectMessage(
    id = id,
    name = resolveDisplayName(currentUserId, chatUsersMap),
    type = type,
    createdAt = createdAt,
    lastActivityAt = lastActivityAt,
)
