package com.example.shine.core.notification.session

import com.example.shine.core.data.repository.NotificationRepository
import com.example.shine.core.session.SessionPreloadTask
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationSessionPreloadTask @Inject constructor(
    private val notificationRepository: NotificationRepository,
) : SessionPreloadTask {

    override val awaitCompletion: Boolean = false

    override suspend fun preload(workspaceId: String) {
        notificationRepository.registerFcmToken()
    }
}
