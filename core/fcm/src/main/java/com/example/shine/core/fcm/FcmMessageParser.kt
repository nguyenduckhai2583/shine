package com.example.shine.core.fcm

import com.example.shine.core.common.util.toJsonObject
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement

data class FcmNotificationPayload(
    val title: String,
    val description: String,
    val data: FcmMessageDataDto,
)

object FcmMessageParser {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        decodeEnumsCaseInsensitive = true
    }

    fun parse(
        rawData: Map<String, String>,
        title: String? = null,
        description: String? = null,
    ): FcmNotificationPayload? {
        if (title.isNullOrBlank() || description.isNullOrBlank()) return null

        val data = runCatching {
            json.decodeFromJsonElement<FcmMessageDataDto>(rawData.toJsonObject())
        }.getOrNull() ?: return null

        return FcmNotificationPayload(
            title = title,
            description = description,
            data = data,
        )
    }
}
