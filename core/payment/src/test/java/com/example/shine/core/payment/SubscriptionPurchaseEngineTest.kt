package com.example.shine.core.payment

import android.app.Activity
import com.example.shine.core.payment.engine.BillingFlowRequest
import com.example.shine.core.payment.engine.BillingProductType
import com.example.shine.core.payment.engine.BillingReplacement
import com.example.shine.core.payment.engine.SubscriptionPurchaseEngine
import com.example.shine.core.payment.engine.resolveSubscriptionReplacement
import com.example.shine.core.payment.model.BillingError
import com.example.shine.core.payment.model.BillingException
import com.example.shine.core.payment.model.ProductPurchase
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock

class SubscriptionPurchaseEngineTest {

    private val client = FakePlayBillingClient()
    private val engine = SubscriptionPurchaseEngine(client)

    @Test
    fun launchPurchase_whenQueryActivePurchasesFails_abortsWithoutLaunchingFlow() = runTest {
        client.purchasesResult = Result.failure(BillingException(BillingError.BillingUnavailable))

        val result = engine.launchPurchase(
            activity = mock(Activity::class.java),
            productId = "shine_pro",
            obfuscatedUserId = "user_1",
            basePlanId = "yearly",
        )

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull() as BillingException
        assertEquals(BillingError.BillingUnavailable, exception.error)
        assertEquals(listOf(BillingProductType.SUBS), client.queriedProductTypes)
        assertNull(client.lastFlowRequest)
    }

    @Test
    fun launchPurchase_withoutActiveSubscription_sendsSubscriptionFlowWithoutReplacement() = runTest {
        val result = engine.launchPurchase(
            activity = mock(Activity::class.java),
            productId = "shine_pro",
            obfuscatedUserId = "user_1",
            basePlanId = "yearly",
        )

        assertTrue(result.isSuccess)
        assertEquals(
            BillingFlowRequest.Subscription(
                productId = "shine_pro",
                obfuscatedUserId = "user_1",
                basePlanId = "yearly",
                replacement = null,
            ),
            client.lastFlowRequest,
        )
    }

    @Test
    fun launchPurchase_withActiveSubscription_configuresReplacementAndOldPurchaseToken() = runTest {
        val activeMonthly = ProductPurchase(
            token = "tok_monthly_old",
            productIds = listOf("shine_pro"),
            isAcknowledged = true,
            isPending = false,
            obfuscatedAccountId = "user_1",
        )
        client.purchasesResult = Result.success(listOf(activeMonthly))

        val result = engine.launchPurchase(
            activity = mock(Activity::class.java),
            productId = "shine_pro",
            obfuscatedUserId = "user_1",
            basePlanId = "yearly",
        )

        assertTrue(result.isSuccess)
        assertEquals(
            BillingFlowRequest.Subscription(
                productId = "shine_pro",
                obfuscatedUserId = "user_1",
                basePlanId = "yearly",
                replacement = BillingReplacement(
                    oldProductId = "shine_pro",
                    oldPurchaseToken = "tok_monthly_old",
                ),
            ),
            client.lastFlowRequest,
        )
    }

    @Test
    fun resolveSubscriptionReplacement_selectsActiveNonPendingSubscriptionForUser() {
        val otherUserSub = ProductPurchase(
            token = "tok_other",
            productIds = listOf("shine_pro"),
            isAcknowledged = true,
            isPending = false,
            obfuscatedAccountId = "user_other",
        )
        val pendingSub = ProductPurchase(
            token = "tok_pending",
            productIds = listOf("shine_pro"),
            isAcknowledged = false,
            isPending = true,
            obfuscatedAccountId = "user_1",
        )
        val activeMonthly = ProductPurchase(
            token = "tok_monthly_1",
            productIds = listOf("shine_pro"),
            isAcknowledged = true,
            isPending = false,
            obfuscatedAccountId = "user_1",
        )

        val resolved = resolveSubscriptionReplacement(
            activePurchases = listOf(otherUserSub, pendingSub, activeMonthly),
            obfuscatedUserId = "user_1",
        )

        assertEquals(
            BillingReplacement(oldProductId = "shine_pro", oldPurchaseToken = "tok_monthly_1"),
            resolved,
        )
        assertNull(resolveSubscriptionReplacement(listOf(otherUserSub, pendingSub), "user_1"))
    }
}
