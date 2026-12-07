package com.example.shine.feature.share

import com.example.shine.core.model.Channel
import com.example.shine.core.model.DirectMessage

sealed interface ShareTarget {
    val id: String
    val name: String
    val recencySeconds: Long

    data class ChannelTarget(
        val channel: Channel,
        override val recencySeconds: Long,
    ) : ShareTarget {
        override val id: String get() = channel.id
        override val name: String get() = channel.name
    }

    data class DmTarget(
        val directMessage: DirectMessage,
        override val recencySeconds: Long,
    ) : ShareTarget {
        override val id: String get() = directMessage.id
        override val name: String get() = directMessage.name
    }
}

data class ShareUiState(
    val imageUris: List<String> = emptyList(),
    val searchQuery: String = "",
    val targets: List<ShareTarget> = emptyList(),
    val isLoading: Boolean = true,
)
