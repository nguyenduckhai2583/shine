package com.example.shine.feature.dm.api

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import com.example.shine.core.navigation.AuthenticatedNavKey
import com.example.shine.core.navigation.deeplink.InternalDeepLinks
import kotlinx.serialization.Serializable

@Serializable
data class DirectMessageDetailNavKey(
    val dmId: String,
    val messageId: String? = null,
    val shareImageUris: List<String> = emptyList(),
) : AuthenticatedNavKey

object DmDeepLinks {
    const val PATH_CHAT = "chat"
    const val PATH_DIRECT_MESSAGES = "direct-messages"

    private fun baseUrl(host: String) = "${InternalDeepLinks.SCHEME_HTTPS}://$host/$PATH_CHAT/$PATH_DIRECT_MESSAGES"

    fun dmUri(host: String, dmId: String, messageId: String? = null): Uri {
        val path = listOfNotNull(dmId, messageId?.takeIf { it.isNotBlank() })
            .joinToString(separator = "/") { Uri.encode(it) }
        return "${baseUrl(host)}/$path".toUri()
    }

    fun dmPattern(host: String): String = "${baseUrl(host)}/{dmId}"

    fun dmWithMessagePattern(host: String): String = "${dmPattern(host)}/{messageId}"
}

object DmIntent {

    fun create(
        context: Context,
        host: String,
        dmId: String,
        messageId: String? = null,
        flags: Int = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP,
    ): Intent = Intent(
        Intent.ACTION_VIEW,
        DmDeepLinks.dmUri(host = host, dmId = dmId, messageId = messageId),
    ).apply {
        setPackage(context.packageName)
        this.flags = flags
    }
}
