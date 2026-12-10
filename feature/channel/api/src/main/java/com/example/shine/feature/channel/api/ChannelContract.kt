package com.example.shine.feature.channel.api

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import com.example.shine.core.navigation.AuthenticatedNavKey
import com.example.shine.core.navigation.deeplink.InternalDeepLinks
import kotlinx.serialization.Serializable

@Serializable
data class ChannelDetailNavKey(
    val channelId: String,
    val messageId: String? = null,
    val shareImageUris: List<String> = emptyList(),
) : AuthenticatedNavKey

object ChannelDeepLinks {
    const val PATH_CHAT = "chat"
    const val PATH_CHANNELS = "channels"

    private fun baseUrl(host: String) = "${InternalDeepLinks.SCHEME_HTTPS}://$host/$PATH_CHAT/$PATH_CHANNELS"

    fun channelUri(host: String, channelId: String, messageId: String? = null): Uri {
        val path = listOfNotNull(channelId, messageId?.takeIf { it.isNotBlank() })
            .joinToString(separator = "/") { Uri.encode(it) }
        return "${baseUrl(host)}/$path".toUri()
    }

    fun channelPattern(host: String): String = "${baseUrl(host)}/{channelId}"

    fun channelWithMessagePattern(host: String): String = "${channelPattern(host)}/{messageId}"
}

object ChannelIntent {

    fun create(
        context: Context,
        host: String,
        channelId: String,
        messageId: String? = null,
        flags: Int = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP,
    ): Intent = Intent(
        Intent.ACTION_VIEW,
        ChannelDeepLinks.channelUri(host = host, channelId = channelId, messageId = messageId),
    ).apply {
        setPackage(context.packageName)
        this.flags = flags
    }
}
