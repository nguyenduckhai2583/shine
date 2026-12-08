package com.example.shine.core.network.dto

import com.example.shine.core.model.ConversationType
import com.example.shine.core.network.di.NetworkModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DirectMessageDtoTest {

    @Test
    fun toDomain_withCustomName_usesCustomName() {
        val dto = DirectMessageDto(
            id = "dm-1",
            name = "Project Discussion",
            lastActivityAt = 1000L,
        )

        val domain = dto.toDomain(currentUserId = "user-me")
        assertEquals("dm-1", domain.id)
        assertEquals("Project Discussion", domain.name)
        assertEquals(1000L, domain.lastActivityAt)
    }

    @Test
    fun toDomain_withoutName_usesOtherMemberName() {
        val dto = DirectMessageDto(
            id = "dm-2",
            name = null,
            members = listOf(
                DirectMessageMemberDto(id = "user-me", firstName = "My", lastName = "Self"),
                DirectMessageMemberDto(id = "user-other", firstName = "Jane", lastName = "Doe"),
            ),
            lastActivityAt = 2000L,
        )

        val domain = dto.toDomain(currentUserId = "user-me")
        assertEquals("Jane Doe", domain.name)
        assertEquals(2000L, domain.lastActivityAt)
    }

    @Test
    fun toDomain_withoutNameOrMembers_resolvesFromChatUsersMap() {
        val dto = DirectMessageDto(
            id = "dm-3",
            name = null,
            recipientIds = listOf("user-me", "user-other"),
            createdAt = 3000L,
        )

        val chatUsers = mapOf("user-other" to "Bob Smith")
        val domain = dto.toDomain(currentUserId = "user-me", chatUsersMap = chatUsers)
        assertEquals("Bob Smith", domain.name)
        assertEquals(3000L, domain.createdAt)
        assertNull(domain.lastActivityAt)
    }

    @Test
    fun deserialize_handlesKnownAndUnknownConversationTypes() {
        val json = NetworkModule.provideJson()

        val groupDto = json.decodeFromString<DirectMessageDto>(
            """{"id":"dm-1","name":"Team","type":"GROUP"}""",
        )
        val unknownDto = json.decodeFromString<DirectMessageDto>(
            """{"id":"dm-2","name":"Future","type":"UNKNOWN_FUTURE_TYPE"}""",
        )
        val nullDto = json.decodeFromString<DirectMessageDto>(
            """{"id":"dm-3","name":"NullType","type":null}""",
        )

        assertEquals(ConversationType.GROUP, groupDto.type)
        assertEquals(ConversationType.DIRECT, unknownDto.type)
        assertEquals(ConversationType.DIRECT, nullDto.type)
    }
}
