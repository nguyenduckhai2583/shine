package com.example.shine.core.data.payment

import com.example.shine.core.common.util.AppLifecycleMonitor
import com.example.shine.core.data.testdoubles.FakePaymentEngine
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.model.BillingUpdate
import com.example.shine.core.model.PlayPurchase
import com.example.shine.core.model.Session
import com.example.shine.core.model.User
import com.example.shine.core.testing.repository.FakePaymentRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PaymentLifecycleManagerTest {

    @Test
    fun `unauthenticated state ignores billing updates and foreground transitions`() = runTest {
        val sessionDataSource = testSessionLocalDataSource(initialSession = null)
        val engine = FakePaymentEngine()
        val repository = FakePaymentRepository()
        val lifecycleMonitor = TestAppLifecycleMonitor(initialForeground = false)
        val manager = PaymentLifecycleManager(sessionDataSource, lifecycleMonitor, engine, repository, this)

        manager.start()
        lifecycleMonitor.setForeground(true)
        engine.emitUpdate(BillingUpdate.Pending("shine_pro"))
        advanceUntilIdle()

        assertEquals(0, repository.refreshCalls)
        assertEquals(0, repository.clearSessionCalls)
        assertTrue(repository.receivedUpdates.isEmpty())
        manager.stop()
    }

    @Test
    fun `authenticated user collects billing updates even while backgrounded for Play sheet, syncs on foreground, and cleans up on sign out`() = runTest {
        val sessionDataSource = testSessionLocalDataSource(initialSession = null)
        val engine = FakePaymentEngine()
        val repository = FakePaymentRepository()
        val lifecycleMonitor = TestAppLifecycleMonitor(initialForeground = true)
        val manager = PaymentLifecycleManager(sessionDataSource, lifecycleMonitor, engine, repository, this)

        manager.start()
        advanceUntilIdle()
        assertEquals(0, repository.refreshCalls)

        // 1. Login User 1 while in foreground -> starts updates listener & immediate entitlement sync
        sessionDataSource.save(Session(token = "tok_1", user = User(id = "user_1"), workspaceId = "ws_1"))
        advanceUntilIdle()
        assertEquals(1, repository.refreshCalls)

        // 2. App goes background (e.g., Google Play sheet or banking 2FA overlays Activity) ->
        // BillingUpdate.Purchased is STILL collected and forwarded!
        lifecycleMonitor.setForeground(false)
        advanceUntilIdle()
        val purchase = PlayPurchase(token = "tok_p1", productIds = listOf("shine_pro"), isAcknowledged = false)
        engine.emitUpdate(BillingUpdate.Purchased(purchase))
        advanceUntilIdle()
        assertEquals(listOf(BillingUpdate.Purchased(purchase)), repository.receivedUpdates)

        // 3. Resume foreground -> syncs entitlement again
        lifecycleMonitor.setForeground(true)
        advanceUntilIdle()
        assertEquals(2, repository.refreshCalls)

        // 4. Sign out -> stops updates listener and clears session
        sessionDataSource.clear()
        advanceUntilIdle()
        assertEquals(1, repository.clearSessionCalls)

        // Emissions after sign-out are ignored
        engine.emitUpdate(BillingUpdate.UserCancelled)
        advanceUntilIdle()
        assertEquals(1, repository.receivedUpdates.size)

        manager.stop()
    }

    @Test
    fun `switching directly between two users clears previous session and restarts updates listener`() = runTest {
        val sessionDataSource = testSessionLocalDataSource(
            initialSession = Session(token = "tok_1", user = User(id = "user_1"), workspaceId = "ws_1"),
        )
        val engine = FakePaymentEngine()
        val repository = FakePaymentRepository()
        val lifecycleMonitor = TestAppLifecycleMonitor(initialForeground = true)
        val manager = PaymentLifecycleManager(sessionDataSource, lifecycleMonitor, engine, repository, this)

        manager.start()
        advanceUntilIdle()
        assertEquals(1, repository.refreshCalls)
        assertEquals(0, repository.clearSessionCalls)

        sessionDataSource.save(Session(token = "tok_2", user = User(id = "user_2"), workspaceId = "ws_2"))
        advanceUntilIdle()

        assertEquals(1, repository.clearSessionCalls)
        assertEquals(2, repository.refreshCalls)

        engine.emitUpdate(BillingUpdate.Pending("shine_pro"))
        advanceUntilIdle()
        assertEquals(listOf(BillingUpdate.Pending("shine_pro")), repository.receivedUpdates)

        manager.stop()
    }
}

private class TestAppLifecycleMonitor(initialForeground: Boolean) : AppLifecycleMonitor {
    private val _isInForeground = MutableStateFlow(initialForeground)
    override val isInForeground: Flow<Boolean> = _isInForeground.asStateFlow()

    fun setForeground(foreground: Boolean) {
        _isInForeground.value = foreground
    }
}
