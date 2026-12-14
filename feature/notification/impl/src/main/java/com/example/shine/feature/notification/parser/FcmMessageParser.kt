package com.example.shine.feature.notification.parser

import com.example.shine.core.common.util.toJsonObject
import com.example.shine.feature.notification.model.FcmMessageData
import com.example.shine.feature.notification.model.FcmNotificationPayload
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement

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
            json.decodeFromJsonElement<FcmMessageData>(rawData.toJsonObject())
        }.getOrNull() ?: return null

        return FcmNotificationPayload(
            title = title,
            description = description,
            data = data,
        )
    }
}
