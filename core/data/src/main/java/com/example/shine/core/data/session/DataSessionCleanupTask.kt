package com.example.shine.core.data.session

import com.example.shine.core.data.alarm.AlarmScheduler
import com.example.shine.core.data.sync.ChannelSyncScheduler
import com.example.shine.core.database.ShineDatabase
import com.example.shine.core.database.di.InMemoryDatabase
import com.example.shine.core.session.SessionCleanupTask
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataSessionCleanupTask @Inject constructor(
    private val database: ShineDatabase,
    @InMemoryDatabase private val inMemoryDatabase: ShineDatabase,
    private val channelSyncScheduler: ChannelSyncScheduler,
    private val alarmScheduler: AlarmScheduler,
) : SessionCleanupTask {

    override suspend fun cleanUp() {
        channelSyncScheduler.cancelSync()
        database.alarmDao().getAllAlarms().forEach { alarm ->
            alarmScheduler.cancel(alarm.id)
        }
        database.clearAll()
        inMemoryDatabase.clearAll()
    }
}
