package com.example.shine.core.data.testdoubles

import com.example.shine.core.network.AuthApi
import com.example.shine.core.network.dto.SessionDto
import com.example.shine.core.network.dto.SignInRequest
import com.example.shine.core.network.dto.UserDto

class FakeAuthApi : AuthApi {
    var requireTwoFactor: Boolean = false
    var nextError: Throwable? = null

    override suspend fun signIn(request: SignInRequest): SessionDto {
        nextError?.let { throw it }
        if (requireTwoFactor) {
            return SessionDto(
                token = "temp-token",
                refreshToken = null,
                expireAt = null,
                user = null,
                isTmpToken = true,
            )
        }
        return SessionDto(
            token = "mock-token",
            refreshToken = "mock-refresh",
            expireAt = 123456789L,
            user = UserDto(
                id = "u-1",
                email = request.email,
                firstName = "Test",
                lastName = "User",
            ),
        )
    }
}
