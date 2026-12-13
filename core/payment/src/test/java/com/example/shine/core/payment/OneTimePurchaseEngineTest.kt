package com.example.shine.core.payment

import android.app.Activity
import com.example.shine.core.payment.engine.BillingFlowRequest
import com.example.shine.core.payment.engine.ConsumablePurchaseEngine
import com.example.shine.core.payment.engine.NonConsumablePurchaseEngine
import com.example.shine.core.payment.model.PaymentEvent
import com.example.shine.core.payment.model.ProductPurchase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock

@OptIn(ExperimentalCoroutinesApi::class)
class OneTimePurchaseEngineTest {

    private val client = FakePlayBillingClient()
    private val consumableEngine = ConsumablePurchaseEngine(client)
    private val nonConsumableEngine = NonConsumablePurchaseEngine(client)

    @Test
    fun events_forwardsPaymentEventsFromClient() = runTest {
        var received: PaymentEvent? = null
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            received = consumableEngine.events.first()
        }

        client.emitEvent(PaymentEvent.UserCancelled)
        job.join()

        assertEquals(PaymentEvent.UserCancelled, received)
    }

    @Test
    fun launchPurchase_sendsOneTimeFlowRequest() = runTest {
        val result = consumableEngine.launchPurchase(
            activity = mock(Activity::class.java),
            productId = "coins_100",
            obfuscatedUserId = "user_1",
        )

        assertTrue(result.isSuccess)
        assertEquals(
            BillingFlowRequest.OneTime(
                productId = "coins_100",
                obfuscatedUserId = "user_1",
            ),
            client.lastFlowRequest,
        )
    }

    @Test
    fun consumableAndNonConsumableFinalization_behaviorMatchesProductType() = runTest {
        val unacknowledged = ProductPurchase(
            token = "tok_1",
            productIds = listOf("coins_100"),
            isAcknowledged = false,
            isPending = false,
        )
        val acknowledged = unacknowledged.copy(isAcknowledged = true)
        val pending = unacknowledged.copy(isPending = true)

        assertTrue(consumableEngine.needsFinalization(unacknowledged))
        assertTrue(consumableEngine.needsFinalization(acknowledged))
        assertFalse(consumableEngine.needsFinalization(pending))

        consumableEngine.finalizePurchase(unacknowledged)
        assertEquals(listOf("tok_1"), client.consumedTokens)

        assertTrue(nonConsumableEngine.needsFinalization(unacknowledged))
        assertFalse(nonConsumableEngine.needsFinalization(acknowledged))
        assertFalse(nonConsumableEngine.needsFinalization(pending))

        nonConsumableEngine.finalizePurchase(acknowledged)
        assertTrue(client.acknowledgedTokens.isEmpty())

        nonConsumableEngine.finalizePurchase(unacknowledged)
        assertEquals(listOf("tok_1"), client.acknowledgedTokens)
    }
}
