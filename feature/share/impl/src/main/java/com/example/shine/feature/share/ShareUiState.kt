package com.example.shine.feature.share

import com.example.shine.core.model.Channel
import com.example.shine.core.model.Conversation
import com.example.shine.core.model.DirectMessage

sealed interface ShareTarget {
    val conversation: Conversation
    val id: String get() = conversation.id
    val name: String get() = conversation.name
    val recencySeconds: Long get() = conversation.lastUpdatedAt

    data class ChannelTarget(
        val channel: Channel,
    ) : ShareTarget {
        override val conversation: Conversation get() = channel
    }

    data class DmTarget(
        val directMessage: DirectMessage,
    ) : ShareTarget {
        override val conversation: Conversation get() = directMessage
    }
}

data class ShareUiState(
    val imageUris: List<String> = emptyList(),
    val searchQuery: String = "",
    val targets: List<ShareTarget> = emptyList(),
    val isLoading: Boolean = true,
)
