package com.example.shine.core.data.testdoubles

import androidx.room.DatabaseConfiguration
import androidx.room.InvalidationTracker
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.example.shine.core.database.ShineDatabase
import com.example.shine.core.database.dao.AlarmDao
import com.example.shine.core.database.dao.ChannelDao
import com.example.shine.core.database.dao.ConversationSettingDao
import com.example.shine.core.database.dao.DirectMessageDao
import com.example.shine.core.database.dao.ProjectDao
import com.example.shine.core.database.dao.ProjectRemoteKeyDao
import com.example.shine.core.database.dao.UserDao
import com.example.shine.core.database.dao.WorkspaceDao

@Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
class FakeShineDatabase(
    private val workspaceDao: WorkspaceDao = FakeWorkspaceDao(),
    private val userDao: UserDao = FakeUserDao(),
    private val channelDao: ChannelDao = FakeChannelDao(),
    private val directMessageDao: DirectMessageDao = FakeDirectMessageDao(),
    private val conversationSettingDao: ConversationSettingDao = FakeConversationSettingDao(),
    private val projectDao: ProjectDao = FakeProjectDao(),
    private val projectRemoteKeyDao: ProjectRemoteKeyDao = FakeProjectRemoteKeyDao(),
    private val alarmDao: AlarmDao = FakeAlarmDao(),
) : ShineDatabase() {

    var clearAllCount: Int = 0
        private set

    override fun workspaceDao(): WorkspaceDao = workspaceDao
    override fun userDao(): UserDao = userDao
    override fun channelDao(): ChannelDao = channelDao
    override fun directMessageDao(): DirectMessageDao = directMessageDao
    override fun conversationSettingDao(): ConversationSettingDao = conversationSettingDao
    override fun projectDao(): ProjectDao = projectDao
    override fun projectRemoteKeyDao(): ProjectRemoteKeyDao = projectRemoteKeyDao
    override fun alarmDao(): AlarmDao = alarmDao

    override suspend fun <R> runTransaction(block: suspend () -> R): R = block()

    override fun clearAll() {
        clearAllCount++
        clearAllTables()
    }

    override fun clearAllTables() = Unit

    override fun createOpenHelper(config: DatabaseConfiguration): SupportSQLiteOpenHelper =
        error("Not used in JVM unit tests")

    override fun createInvalidationTracker(): InvalidationTracker =
        error("Not used in JVM unit tests")
}
