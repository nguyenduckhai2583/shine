package com.example.shine.core.testing.data

import com.example.shine.core.model.Alarm
import com.example.shine.core.model.Channel
import com.example.shine.core.model.ConversationType
import com.example.shine.core.model.DirectMessage
import com.example.shine.core.model.Project
import com.example.shine.core.model.Session
import com.example.shine.core.model.SyncStatus
import com.example.shine.core.model.User
import com.example.shine.core.model.Workspace
import java.time.DayOfWeek

fun testUser(
    id: String = "user-1",
    email: String? = "jane@example.com",
    firstName: String? = "Jane",
    lastName: String? = "Doe",
    avatarUrl: String? = "https://example.com/avatar.jpg",
) = User(
    id = id,
    email = email,
    firstName = firstName,
    lastName = lastName,
    avatarUrl = avatarUrl,
)

fun testSession(
    token: String = "token",
    refreshToken: String? = "refresh",
    expireAt: Long? = null,
    user: User? = testUser(),
    workspaceId: String? = "ws-1",
) = Session(
    token = token,
    refreshToken = refreshToken,
    expireAt = expireAt,
    user = user,
    workspaceId = workspaceId,
)

fun testWorkspace(
    id: String = "ws-1",
    name: String = "Workspace 1",
    isActive: Boolean = true,
    subdomain: String? = null,
    logoUrl: String? = null,
) = Workspace(
    id = id,
    name = name,
    isActive = isActive,
    subdomain = subdomain,
    logoUrl = logoUrl,
)

fun testChannel(
    id: String = "channel-1",
    name: String = "general",
    isPrivate: Boolean = false,
    isEncrypted: Boolean = false,
    isDefault: Boolean = true,
    categoryName: String? = null,
    createdAt: Long? = null,
    lastActivityAt: Long? = null,
    syncStatus: SyncStatus = SyncStatus.SYNCED,
    syncErrorMessage: String? = null,
) = Channel(
    id = id,
    name = name,
    isPrivate = isPrivate,
    isEncrypted = isEncrypted,
    isDefault = isDefault,
    categoryName = categoryName,
    createdAt = createdAt,
    lastActivityAt = lastActivityAt,
    syncStatus = syncStatus,
    syncErrorMessage = syncErrorMessage,
)

fun testDirectMessage(
    id: String = "dm-1",
    name: String = "Alice",
    type: ConversationType = ConversationType.DIRECT,
    createdAt: Long? = null,
    lastActivityAt: Long? = null,
) = DirectMessage(
    id = id,
    name = name,
    type = type,
    createdAt = createdAt,
    lastActivityAt = lastActivityAt,
)

fun testProject(
    id: String = "proj-1",
    name: String = "Project Alpha",
    prefix: String? = "PA",
    status: String? = "ACTIVE",
    logoUrl: String? = null,
    leaderName: String? = "John Doe",
) = Project(
    id = id,
    name = name,
    prefix = prefix,
    status = status,
    logoUrl = logoUrl,
    leaderName = leaderName,
)

fun testAlarm(
    id: String = "alarm-1",
    hour: Int = 7,
    minute: Int = 30,
    label: String = "Morning Standup",
    isEnabled: Boolean = true,
    repeatDays: Set<DayOfWeek> = emptySet(),
) = Alarm(
    id = id,
    hour = hour,
    minute = minute,
    label = label,
    isEnabled = isEnabled,
    repeatDays = repeatDays,
)
