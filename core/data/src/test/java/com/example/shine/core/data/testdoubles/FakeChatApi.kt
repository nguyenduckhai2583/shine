package com.example.shine.core.data.testdoubles

import com.example.shine.core.network.ChatApi
import com.example.shine.core.network.dto.ChannelDto
import com.example.shine.core.network.dto.CreateChannelRequestDto
import com.example.shine.core.network.dto.DirectMessageDto

class FakeChatApi : ChatApi {
    val channels = mutableListOf<ChannelDto>()
    val directMessages = mutableListOf<DirectMessageDto>()
    var nextError: Throwable? = null
    private var nextId = 1

    override suspend fun getChannels(workspaceId: String?): List<ChannelDto> {
        nextError?.let { throw it }
        return channels.toList()
    }

    override suspend fun createChannel(
        request: CreateChannelRequestDto,
        workspaceId: String?,
    ): ChannelDto {
        nextError?.let { throw it }
        val created = ChannelDto(id = "server-${nextId++}", name = request.name)
        channels.add(created)
        return created
    }

    override suspend fun getConversation(id: String): ChannelDto {
        nextError?.let { throw it }
        return channels.find { it.id == id } ?: ChannelDto(id = id, name = "Conversation $id")
    }

    override suspend fun getDirectMessages(): List<DirectMessageDto> {
        nextError?.let { throw it }
        return directMessages.toList()
    }
}
