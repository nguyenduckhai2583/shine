package com.example.shine.core.notification

import com.example.shine.core.common.crash.CrashReporter
import com.example.shine.core.common.notification.FcmTokenProvider
import com.google.firebase.Firebase
import com.google.firebase.messaging.messaging
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class FirebaseFcmTokenProvider @Inject constructor(
    private val crashReporter: CrashReporter,
) : FcmTokenProvider {

    @Suppress("DEPRECATION")
    override suspend fun getToken(): String? = suspendCancellableCoroutine { continuation ->
        Firebase.messaging.token.addOnCompleteListener { task ->
            if (!continuation.isActive) return@addOnCompleteListener
            if (task.isSuccessful) {
                continuation.resume(task.result?.takeIf { it.isNotBlank() })
            } else {
                task.exception?.let(crashReporter::recordException)
                continuation.resume(null)
            }
        }
    }
}
