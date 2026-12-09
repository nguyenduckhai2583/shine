package com.example.shine.core.notification

import com.example.shine.core.common.crash.CrashReporter
import com.example.shine.core.common.di.ApplicationScope
import com.example.shine.core.data.repository.NotificationRepository
import com.example.shine.core.session.SessionManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ShineFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var notificationRepository: NotificationRepository

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var crashReporter: CrashReporter

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        applicationScope.launch {
            if (sessionManager.getSession() == null) return@launch
            notificationRepository.registerFcmToken(token)
                .onFailure(crashReporter::recordException)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        notificationHelper.showNotification(message)
    }
}
