package com.example.shine.core.testing.domain

import com.example.shine.core.domain.SignOutUseCase

class FakeSignOutUseCase : SignOutUseCase {

    var isSignedOut: Boolean = false
        private set

    var onSignOut: (suspend () -> Unit)? = null

    override suspend operator fun invoke() {
        isSignedOut = true
        onSignOut?.invoke()
    }
}
