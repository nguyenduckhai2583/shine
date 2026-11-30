package com.example.shine.core.datastore

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.example.shine.core.datastore.security.CryptoManager
import com.example.shine.core.model.Session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

fun testSessionLocalDataSource(
    initialSession: Session? = null,
    dataStore: InMemoryDataStore<Preferences> = InMemoryDataStore(emptyPreferences()),
    cryptoManager: CryptoManager = FakeCryptoManager(),
    json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    },
): SessionLocalDataSource = SessionLocalDataSource(
    dataStore = dataStore,
    json = json,
    cryptoManager = cryptoManager,
).also { local ->
    if (initialSession != null) {
        runBlocking { local.save(initialSession) }
    }
}

fun testSessionManager(
    scope: CoroutineScope,
    initialSession: Session? = null,
    sessionLocalDataSource: SessionLocalDataSource = testSessionLocalDataSource(initialSession),
): SessionManager = SessionManager(
    sessionLocalDataSource = sessionLocalDataSource,
    scope = scope,
)
