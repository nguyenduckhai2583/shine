package com.example.shine.core.common.util

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

fun Map<String, String>.toJsonObject(): JsonObject =
    JsonObject(mapValues { JsonPrimitive(it.value) })
