package com.example.shine.core.common.error

import java.io.IOException

enum class AppErrorEnum {
    NO_INTERNET,
    TIMEOUT,
    BAD_REQUEST,
    SERVER,
    UNKNOWN,
}

class AppException(
    val type: AppErrorEnum,
    val errorMessage: String? = null,
    val statusCode: Int? = null,
    cause: Throwable? = null,
) : Exception(errorMessage ?: type.name, cause) {

    constructor(type: AppErrorEnum, cause: Throwable?) : this(
        type = type,
        errorMessage = null,
        statusCode = null,
        cause = cause,
    )

    constructor(type: AppErrorEnum, errorMessage: String?, cause: Throwable? = null) : this(
        type = type,
        errorMessage = errorMessage,
        statusCode = null,
        cause = cause,
    )
}

private const val HTTP_TOO_MANY_REQUESTS = 429

val Throwable.shouldRetry: Boolean
    get() = when (this) {
        is IOException -> true

        is AppException -> when (type) {
            AppErrorEnum.NO_INTERNET,
            AppErrorEnum.TIMEOUT,
            AppErrorEnum.SERVER,
            -> true

            AppErrorEnum.BAD_REQUEST -> statusCode == HTTP_TOO_MANY_REQUESTS

            AppErrorEnum.UNKNOWN -> false
        }

        else -> false
    }
