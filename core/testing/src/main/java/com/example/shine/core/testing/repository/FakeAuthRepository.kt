package com.example.shine.core.testing.repository

import com.example.shine.core.data.repository.AuthRepository
import com.example.shine.core.model.Session
import com.example.shine.core.model.SignInStatus
import com.example.shine.core.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeAuthRepository(
    initialSession: Session? = null,
) : AuthRepository {

    private val _session = MutableStateFlow(initialSession)
    override val session: StateFlow<Session?> = _session.asStateFlow()

    var requireTwoFactor: Boolean = false
    var nextError: Throwable? = null

    fun setSession(session: Session?) {
        _session.value = session
    }

    override suspend fun signIn(email: String, password: String): Result<SignInStatus> {
        nextError?.let { return Result.failure(it) }

        if (requireTwoFactor) {
            return Result.success(SignInStatus.TwoFactorRequired(tmpToken = "tmp-token"))
        }

        val base = _session.value ?: Session(token = "token", workspaceId = "test-ws")
        val updated = base.copy(
            user = (base.user ?: User(id = "test-user")).copy(email = email),
        )
        _session.value = updated
        return Result.success(SignInStatus.Authenticated(updated))
    }

    override suspend fun signOut() {
        _session.value = null
    }
}
