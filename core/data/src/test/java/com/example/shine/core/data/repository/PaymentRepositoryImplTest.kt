package com.example.shine.core.data.repository

import android.app.Activity
import com.example.shine.core.data.testdoubles.FakePaymentApi
import com.example.shine.core.data.testdoubles.FakePaymentEngine
import com.example.shine.core.datastore.testSessionManager
import com.example.shine.core.model.BillingUpdate
import com.example.shine.core.model.PaymentEntitlement
import com.example.shine.core.model.PaymentError
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PaymentType
import com.example.shine.core.model.PlayPurchase
import com.example.shine.core.model.PurchaseStatus
import com.example.shine.core.model.Session
import com.example.shine.core.model.User
import com.example.shine.core.network.dto.EntitlementResponseDto
import com.example.shine.core.network.dto.ProductIdsResponseDto
import com.example.shine.core.network.dto.VerifyPurchaseRequestDto
import com.example.shine.core.network.dto.VerifyPurchaseResponseDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock

@OptIn(ExperimentalCoroutinesApi::class)
class PaymentRepositoryImplTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Test
    fun `refreshEntitlementAndRecoverPurchases trusts Backend exclusively when Play Store has no stuck purchases`() = runTest {
        val api = FakePaymentApi().apply {
            entitlementResponse = EntitlementResponseDto(
                ownedProductIds = listOf("shine_pro"),
                balance = 250,
            )
        }
        val engine = FakePaymentEngine(PaymentType.SUBSCRIPTION)
        val repo = createRepository(engine, api, backgroundScope)

        val result = repo.refreshEntitlementAndRecoverPurchases()

        assertTrue(result.isSuccess)
        assertEquals(
            PaymentEntitlement(ownedProductIds = setOf("shine_pro"), balance = 250),
            repo.entitlement.value,
        )
        assertEquals(1, engine.queryActivePurchasesCalls)
        assertTrue(engine.finalizedTokens.isEmpty())
    }

    @Test
    fun `recovery verifies unfinalized purchase for current user and ignores purchase from another user`() = runTest {
        val foreignStuckPurchase = PlayPurchase(
            token = "tok_foreign",
            productIds = listOf("pack_large"),
            isAcknowledged = false,
            obfuscatedAccountId = "user_other",
        )
        val ownStuckPurchase = PlayPurchase(
            token = "tok_own_stuck",
            productIds = listOf("pack_small"),
            isAcknowledged = false,
            obfuscatedAccountId = "user_1",
        )
        val api = FakePaymentApi().apply {
            entitlementResponse = EntitlementResponseDto(ownedProductIds = emptyList(), balance = 0)
            verifyPurchaseResponse = VerifyPurchaseResponseDto(verified = true, balance = 100)
        }
        val engine = FakePaymentEngine(PaymentType.CONSUMABLE).apply {
            activePurchasesResult = Result.success(listOf(foreignStuckPurchase, ownStuckPurchase))
        }
        val repo = createRepository(engine, api, backgroundScope)

        repo.refreshEntitlementAndRecoverPurchases()

        assertEquals(1, api.verifyRequests.size)
        assertEquals("tok_own_stuck", api.verifyRequests.single().purchaseToken)
        assertEquals(listOf("tok_own_stuck"), engine.finalizedTokens)
        assertEquals(100, repo.entitlement.value.balance)
        assertEquals(PurchaseStatus.Idle, repo.purchaseStatus.value)
    }

    @Test
    fun `onBillingUpdate Purchased verifies with Backend, finalizes on engine, and updates status`() = runTest {
        val api = FakePaymentApi().apply {
            verifyPurchaseResponse = VerifyPurchaseResponseDto(verified = true, balance = 100)
        }
        val engine = FakePaymentEngine(PaymentType.CONSUMABLE)
        val repo = createRepository(engine, api, backgroundScope)

        repo.onBillingUpdate(
            BillingUpdate.Purchased(
                PlayPurchase(
                    token = "tok_consumable_1",
                    productIds = listOf("pack_small"),
                    isAcknowledged = false,
                    obfuscatedAccountId = "user_1",
                ),
            ),
        )

        assertEquals(
            listOf(
                VerifyPurchaseRequestDto(
                    purchaseToken = "tok_consumable_1",
                    productId = "pack_small",
                    paymentType = "CONSUMABLE",
                ),
            ),
            api.verifyRequests,
        )
        assertEquals(listOf("tok_consumable_1"), engine.finalizedTokens)
        assertEquals(100, repo.entitlement.value.balance)
        assertEquals(PurchaseStatus.Succeeded("pack_small"), repo.purchaseStatus.value)

        repo.clearPurchaseStatus()
        assertEquals(PurchaseStatus.Idle, repo.purchaseStatus.value)
    }

    @Test
    fun `subscription purchase selects exact basePlan id and passes authenticated userId automatically`() = runTest {
        val monthly = PaymentProduct.Subscription(
            productId = "shine_pro",
            basePlanId = "monthly",
            offerId = null,
            offerToken = "offer_m",
            title = "Pro Monthly",
            description = "Monthly",
            formattedPrice = "99.000 ₫",
            priceAmountMicros = 99_000_000_000L,
            currencyCode = "VND",
            billingPeriod = "P1M",
        )
        val yearly = PaymentProduct.Subscription(
            productId = "shine_pro",
            basePlanId = "yearly",
            offerId = null,
            offerToken = "offer_y",
            title = "Pro Yearly",
            description = "Yearly",
            formattedPrice = "799.000 ₫",
            priceAmountMicros = 799_000_000_000L,
            currencyCode = "VND",
            billingPeriod = "P1Y",
        )
        val api = FakePaymentApi().apply {
            productIdsResponse = ProductIdsResponseDto(listOf("shine_pro"))
        }
        val engine = FakePaymentEngine(PaymentType.SUBSCRIPTION).apply {
            queryProductsResult = Result.success(listOf(monthly, yearly))
        }
        val repo = createRepository(engine, api, backgroundScope)

        repo.loadCatalog()

        val activity = mock(Activity::class.java)
        repo.purchase(activity, yearly)

        assertEquals(
            listOf(
                FakePaymentEngine.LaunchRequest(
                    id = "shine_pro:yearly",
                    productId = "shine_pro",
                    obfuscatedUserId = "user_1",
                ),
            ),
            engine.launchRequests,
        )
    }

    @Test
    fun `UserCancelled resets purchaseStatus to Idle without emitting error`() = runTest {
        val repo = createRepository(FakePaymentEngine(), FakePaymentApi(), backgroundScope)

        repo.onBillingUpdate(BillingUpdate.Pending("shine_pro"))
        assertEquals(PurchaseStatus.Pending("shine_pro"), repo.purchaseStatus.value)

        repo.onBillingUpdate(BillingUpdate.UserCancelled)
        assertEquals(PurchaseStatus.Idle, repo.purchaseStatus.value)
    }

    @Test
    fun `when backend verification returns false, engine does not finalize and status becomes TransactionFailed`() = runTest {
        val api = FakePaymentApi().apply {
            verifyPurchaseResponse = VerifyPurchaseResponseDto(verified = false)
        }
        val engine = FakePaymentEngine(PaymentType.NON_CONSUMABLE)
        val repo = createRepository(engine, api, backgroundScope)

        repo.onBillingUpdate(
            BillingUpdate.Purchased(
                PlayPurchase(
                    token = "tok_bad",
                    productIds = listOf("remove_ads"),
                    isAcknowledged = false,
                    obfuscatedAccountId = "user_1",
                ),
            ),
        )

        assertEquals(PurchaseStatus.Failed(PaymentError.TransactionFailed), repo.purchaseStatus.value)
        assertTrue(engine.finalizedTokens.isEmpty())
    }

    @Test
    fun `clearSession resets state and disconnects engine`() = runTest {
        val api = FakePaymentApi().apply {
            entitlementResponse = EntitlementResponseDto(ownedProductIds = listOf("shine_pro"), balance = 10)
        }
        val engine = FakePaymentEngine(PaymentType.SUBSCRIPTION)
        val repo = createRepository(engine, api, backgroundScope)

        repo.refreshEntitlementAndRecoverPurchases()
        assertEquals(setOf("shine_pro"), repo.entitlement.value.ownedProductIds)

        repo.clearSession()

        assertTrue(repo.products.value.isEmpty())
        assertEquals(PaymentEntitlement(), repo.entitlement.value)
        assertEquals(PurchaseStatus.Idle, repo.purchaseStatus.value)
        assertEquals(1, engine.disconnectCalls)
    }

    private fun createRepository(
        engine: FakePaymentEngine,
        api: FakePaymentApi,
        scope: CoroutineScope,
        userId: String = "user_1",
    ): PaymentRepositoryImpl {
        val sessionManager = testSessionManager(
            scope = scope,
            initialSession = Session(
                token = "jwt_token",
                user = User(id = userId, email = "dev@shine.com"),
                workspaceId = "ws_1",
            ),
        )
        return PaymentRepositoryImpl(
            paymentEngine = engine,
            paymentApi = api,
            sessionManager = sessionManager,
            ioDispatcher = testDispatcher,
        )
    }
}
