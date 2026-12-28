package com.example.shine.core.data.session

import com.example.shine.alarm.AlarmScheduler
import com.example.shine.core.common.util.suspendRunCatching
import com.example.shine.core.data.sync.ChannelSyncScheduler
import com.example.shine.core.data.sync.FcmTokenSyncScheduler
import com.example.shine.core.database.ShineDatabase
import com.example.shine.core.database.di.InMemoryDatabase
import com.example.shine.core.datastore.UserPreferencesDataSource
import com.example.shine.core.session.SessionCleanupTask
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataSessionCleanupTask @Inject constructor(
    private val database: ShineDatabase,
    @InMemoryDatabase private val inMemoryDatabase: ShineDatabase,
    private val channelSyncScheduler: ChannelSyncScheduler,
    private val fcmTokenSyncScheduler: FcmTokenSyncScheduler,
    private val alarmScheduler: AlarmScheduler,
    private val userPreferences: UserPreferencesDataSource,
) : SessionCleanupTask {

    override suspend fun cleanUp() {
        channelSyncScheduler.cancelSync()
        fcmTokenSyncScheduler.cancelSync()
        for ((id) in database.alarmDao().getAllAlarms()) {
            suspendRunCatching { alarmScheduler.cancel(id) }
        }
        database.clearAll()
        inMemoryDatabase.clearAll()
        suspendRunCatching { userPreferences.setDmLockEnabled(false) }
    }
}
