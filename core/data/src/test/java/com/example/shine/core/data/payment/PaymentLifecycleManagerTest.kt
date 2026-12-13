package com.example.shine.core.data.payment

import com.example.shine.core.common.util.AppLifecycleMonitor
import com.example.shine.core.data.testdoubles.FakePaymentEngine
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.model.Session
import com.example.shine.core.model.User
import com.example.shine.core.payment.model.PaymentEvent
import com.example.shine.core.payment.model.ProductPurchase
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
    fun `unauthenticated state ignores payment events and foreground transitions`() = runTest {
        val sessionDataSource = testSessionLocalDataSource(initialSession = null)
        val engine = FakePaymentEngine()
        val repository = FakePaymentRepository()
        val receivedEvents = mutableListOf<PaymentEvent>()
        val lifecycleMonitor = TestAppLifecycleMonitor(initialForeground = false)
        val manager = PaymentLifecycleManager(
            sessionDataSource,
            lifecycleMonitor,
            engine,
            repository,
            { receivedEvents += it },
            this,
        )

        manager.start()
        lifecycleMonitor.setForeground(foreground = true)
        engine.emitEvent(PaymentEvent.Pending("shine_pro"))
        advanceUntilIdle()

        assertEquals(0, repository.refreshCalls)
        assertEquals(0, repository.clearSessionCalls)
        assertTrue(receivedEvents.isEmpty())
        manager.stop()
    }

    @Test
    fun `authenticated user collects payment events even while backgrounded for Play sheet, syncs on foreground, and cleans up on sign out`() = runTest {
        val sessionDataSource = testSessionLocalDataSource(initialSession = null)
        val engine = FakePaymentEngine()
        val repository = FakePaymentRepository()
        val receivedEvents = mutableListOf<PaymentEvent>()
        val lifecycleMonitor = TestAppLifecycleMonitor(initialForeground = true)
        val manager = PaymentLifecycleManager(
            sessionDataSource,
            lifecycleMonitor,
            engine,
            repository,
            { receivedEvents += it },
            this,
        )

        manager.start()
        advanceUntilIdle()
        assertEquals(0, repository.refreshCalls)

        // 1. Login User 1 while in foreground -> starts events listener & immediate entitlement sync
        sessionDataSource.save(Session(token = "tok_1", user = User(id = "user_1"), workspaceId = "ws_1"))
        advanceUntilIdle()
        assertEquals(1, repository.refreshCalls)

        // 2. App goes background (e.g., Google Play sheet or banking 2FA overlays Activity) ->
        // PaymentEvent.Purchased is STILL collected and forwarded!
        lifecycleMonitor.setForeground(foreground = false)
        advanceUntilIdle()
        val purchase = ProductPurchase(
            token = "tok_p1",
            productIds = listOf("shine_pro"),
            isAcknowledged = false,
            obfuscatedAccountId = "user_1",
        )
        engine.emitEvent(PaymentEvent.Purchased(purchase))
        advanceUntilIdle()
        assertEquals(listOf(PaymentEvent.Purchased(purchase)), receivedEvents)

        // 3. Resume foreground -> syncs entitlement again
        lifecycleMonitor.setForeground(foreground = true)
        advanceUntilIdle()
        assertEquals(2, repository.refreshCalls)

        // 4. Sign out -> stops events listener and clears session
        sessionDataSource.clear()
        advanceUntilIdle()
        assertEquals(1, repository.clearSessionCalls)

        // Emissions after sign-out are ignored
        engine.emitEvent(PaymentEvent.UserCancelled)
        advanceUntilIdle()
        assertEquals(1, receivedEvents.size)

        manager.stop()
    }

    @Test
    fun `switching directly between two users clears previous session and restarts events listener`() = runTest {
        val sessionDataSource = testSessionLocalDataSource(
            initialSession = Session(token = "tok_1", user = User(id = "user_1"), workspaceId = "ws_1"),
        )
        val engine = FakePaymentEngine()
        val repository = FakePaymentRepository()
        val receivedEvents = mutableListOf<PaymentEvent>()
        val lifecycleMonitor = TestAppLifecycleMonitor(initialForeground = true)
        val manager = PaymentLifecycleManager(
            sessionDataSource,
            lifecycleMonitor,
            engine,
            repository,
            { receivedEvents += it },
            this,
        )

        manager.start()
        advanceUntilIdle()
        assertEquals(1, repository.refreshCalls)
        assertEquals(0, repository.clearSessionCalls)

        sessionDataSource.save(Session(token = "tok_2", user = User(id = "user_2"), workspaceId = "ws_2"))
        advanceUntilIdle()

        assertEquals(1, repository.clearSessionCalls)
        assertEquals(2, repository.refreshCalls)

        engine.emitEvent(PaymentEvent.Pending("shine_pro"))
        advanceUntilIdle()
        assertEquals(listOf(PaymentEvent.Pending("shine_pro")), receivedEvents)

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
