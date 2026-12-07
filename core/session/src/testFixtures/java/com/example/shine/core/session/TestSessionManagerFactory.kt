package com.example.shine.core.session

import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.model.Session
import kotlinx.coroutines.CoroutineScope

fun testSessionManager(
    scope: CoroutineScope,
    initialSession: Session? = null,
    sessionLocalDataSource: SessionLocalDataSource = testSessionLocalDataSource(initialSession),
): SessionManager = SessionManager(
    sessionLocalDataSource = sessionLocalDataSource,
    scope = scope,
)
