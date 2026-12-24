package com.example.shine.feature.notification.session

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import com.example.shine.core.session.SessionCleanupTask
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationSessionCleanupTask @Inject constructor(
    @ApplicationContext private val context: Context,
) : SessionCleanupTask {

    override suspend fun cleanUp() {
        NotificationManagerCompat.from(context).cancelAll()
    }
}
