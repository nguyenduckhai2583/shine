package com.example.shine.core.data.repository

import android.app.Activity
import com.example.shine.core.data.testdoubles.FakePaymentApi
import com.example.shine.core.data.testdoubles.FakePaymentEngine
import com.example.shine.core.model.PaymentEntitlement
import com.example.shine.core.model.PaymentError
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PaymentStatus
import com.example.shine.core.model.Session
import com.example.shine.core.model.User
import com.example.shine.core.network.dto.EntitlementResponseDto
import com.example.shine.core.network.dto.ProductIdsResponseDto
import com.example.shine.core.network.dto.VerifyPurchaseRequestDto
import com.example.shine.core.network.dto.VerifyPurchaseResponseDto
import com.example.shine.core.payment.model.BillingError
import com.example.shine.core.payment.model.BillingException
import com.example.shine.core.payment.model.PaymentEvent
import com.example.shine.core.payment.model.ProductInfo
import com.example.shine.core.payment.model.ProductPurchase
import com.example.shine.core.session.testSessionManager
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
        val engine = FakePaymentEngine()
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
        val foreignStuckPurchase = ProductPurchase(
            token = "tok_foreign",
            productIds = listOf("pack_large"),
            isAcknowledged = false,
            obfuscatedAccountId = "user_other",
        )
        val ownStuckPurchase = ProductPurchase(
            token = "tok_own_stuck",
            productIds = listOf("pack_small"),
            isAcknowledged = false,
            obfuscatedAccountId = "user_1",
        )
        val api = FakePaymentApi().apply {
            entitlementResponse = EntitlementResponseDto(ownedProductIds = emptyList(), balance = 0)
            verifyPurchaseResponse = VerifyPurchaseResponseDto(verified = true, balance = 100)
        }
        val engine = FakePaymentEngine(FakePaymentEngine.PurchaseMode.CONSUMABLE).apply {
            activePurchasesResult = Result.success(listOf(foreignStuckPurchase, ownStuckPurchase))
        }
        val repo = createRepository(engine, api, backgroundScope)

        repo.refreshEntitlementAndRecoverPurchases()

        assertEquals(1, api.verifyRequests.size)
        assertEquals("tok_own_stuck", api.verifyRequests.single().purchaseToken)
        assertEquals(listOf("tok_own_stuck"), engine.finalizedTokens)
        assertEquals(100, repo.entitlement.value.balance)
        assertEquals(PaymentStatus.Idle, repo.paymentStatus.value)
    }

    @Test
    fun `recovery skips pending purchase`() = runTest {
        val api = FakePaymentApi()
        val engine = FakePaymentEngine(FakePaymentEngine.PurchaseMode.CONSUMABLE).apply {
            activePurchasesResult = Result.success(
                listOf(
                    ProductPurchase(
                        token = "tok_pending",
                        productIds = listOf("pack_small"),
                        isAcknowledged = false,
                        isPending = true,
                        obfuscatedAccountId = "user_1",
                    ),
                ),
            )
        }
        val repo = createRepository(engine, api, backgroundScope)

        repo.refreshEntitlementAndRecoverPurchases()

        assertTrue(api.verifyRequests.isEmpty())
        assertTrue(engine.finalizedTokens.isEmpty())
    }

    @Test
    fun `recovery does not finalize when backend verification returns false`() = runTest {
        val api = FakePaymentApi().apply {
            verifyPurchaseResponse = VerifyPurchaseResponseDto(verified = false)
        }
        val engine = FakePaymentEngine(FakePaymentEngine.PurchaseMode.CONSUMABLE).apply {
            activePurchasesResult = Result.success(
                listOf(
                    ProductPurchase(
                        token = "tok_unverified",
                        productIds = listOf("pack_small"),
                        isAcknowledged = false,
                        obfuscatedAccountId = "user_1",
                    ),
                ),
            )
        }
        val repo = createRepository(engine, api, backgroundScope)

        repo.refreshEntitlementAndRecoverPurchases()

        assertEquals(1, api.verifyRequests.size)
        assertTrue(engine.finalizedTokens.isEmpty())
    }

    @Test
    fun `onPaymentEvent Purchased verifies with Backend, finalizes on engine, and updates status`() = runTest {
        val api = FakePaymentApi().apply {
            verifyPurchaseResponse = VerifyPurchaseResponseDto(verified = true, balance = 100)
        }
        val engine = FakePaymentEngine(FakePaymentEngine.PurchaseMode.CONSUMABLE)
        val repo = createRepository(engine, api, backgroundScope)

        repo.onPaymentEvent(
            PaymentEvent.Purchased(
                ProductPurchase(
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
                ),
            ),
            api.verifyRequests,
        )
        assertEquals(listOf("tok_consumable_1"), engine.finalizedTokens)
        assertEquals(100, repo.entitlement.value.balance)
        assertEquals(PaymentStatus.Succeeded("pack_small"), repo.paymentStatus.value)

        repo.clearPaymentStatus()
        assertEquals(PaymentStatus.Idle, repo.paymentStatus.value)
    }

    @Test
    fun `loadCatalog maps ProductInfo to domain PaymentProduct and purchase forwards productId and basePlanId`() = runTest {
        val monthlyInfo = ProductInfo.Subscription(
            productId = "shine_pro",
            basePlanId = "monthly",
            offerId = "intro",
            offerToken = "offer_m",
            title = "Pro Monthly",
            description = "Monthly",
            formattedPrice = "99.000 ₫",
            billingPeriod = "P1M",
        )
        val yearlyInfo = ProductInfo.Subscription(
            productId = "shine_pro",
            basePlanId = "yearly",
            offerId = null,
            offerToken = "offer_y",
            title = "Pro Yearly",
            description = "Yearly",
            formattedPrice = "799.000 ₫",
            billingPeriod = "P1Y",
        )
        val api = FakePaymentApi().apply {
            productIdsResponse = ProductIdsResponseDto(listOf("shine_pro"))
        }
        val engine = FakePaymentEngine().apply {
            queryProductsResult = Result.success(listOf(monthlyInfo, yearlyInfo))
        }
        val repo = createRepository(engine, api, backgroundScope)

        repo.loadCatalog()

        val expectedMonthlyDomain = PaymentProduct.Subscription(
            productId = "shine_pro",
            basePlanId = "monthly",
            title = "Pro Monthly",
            description = "Monthly",
            formattedPrice = "99.000 ₫",
            billingPeriod = "P1M",
        )
        val expectedYearlyDomain = PaymentProduct.Subscription(
            productId = "shine_pro",
            basePlanId = "yearly",
            title = "Pro Yearly",
            description = "Yearly",
            formattedPrice = "799.000 ₫",
            billingPeriod = "P1Y",
        )
        assertEquals(listOf(expectedMonthlyDomain, expectedYearlyDomain), repo.products.value)

        val activity = mock(Activity::class.java)
        repo.purchase(activity, expectedYearlyDomain)

        assertEquals(
            listOf(
                FakePaymentEngine.LaunchRequest(
                    productId = "shine_pro",
                    basePlanId = "yearly",
                    obfuscatedUserId = "user_1",
                ),
            ),
            engine.launchRequests,
        )
    }

    @Test
    fun `purchase forwards domain PaymentProduct directly without requiring cached catalog`() = runTest {
        val engine = FakePaymentEngine()
        val repo = createRepository(engine, FakePaymentApi(), backgroundScope)

        val subscription = PaymentProduct.Subscription(
            productId = "shine_pro",
            basePlanId = "monthly",
            title = "Pro Monthly",
            description = "Monthly",
            formattedPrice = "99.000 ₫",
            billingPeriod = "P1M",
        )
        val oneTime = PaymentProduct.OneTime(
            productId = "coins_100",
            title = "Coins",
            description = "Pack",
            formattedPrice = "25.000 ₫",
        )

        val activity = mock(Activity::class.java)
        repo.purchase(activity, subscription)
        repo.purchase(activity, oneTime)

        assertEquals(
            listOf(
                FakePaymentEngine.LaunchRequest(
                    productId = "shine_pro",
                    basePlanId = "monthly",
                    obfuscatedUserId = "user_1",
                ),
                FakePaymentEngine.LaunchRequest(
                    productId = "coins_100",
                    basePlanId = null,
                    obfuscatedUserId = "user_1",
                ),
            ),
            engine.launchRequests,
        )
    }

    @Test
    fun `purchase when engine launch fails sets Failed paymentStatus`() = runTest {
        val engine = FakePaymentEngine().apply {
            launchResult = Result.failure(BillingException(BillingError.ProductUnavailable))
        }
        val repo = createRepository(engine, FakePaymentApi(), backgroundScope)

        val oneTime = PaymentProduct.OneTime(
            productId = "coins_100",
            title = "Coins",
            description = "Pack",
            formattedPrice = "25.000 ₫",
        )
        repo.purchase(mock(Activity::class.java), oneTime)

        assertEquals(PaymentStatus.Failed(PaymentError.ProductUnavailable), repo.paymentStatus.value)
    }

    @Test
    fun `UserCancelled resets paymentStatus to Idle without emitting error`() = runTest {
        val repo = createRepository(FakePaymentEngine(), FakePaymentApi(), backgroundScope)

        repo.onPaymentEvent(PaymentEvent.Pending("shine_pro"))
        assertEquals(PaymentStatus.Pending("shine_pro"), repo.paymentStatus.value)

        repo.onPaymentEvent(PaymentEvent.UserCancelled)
        assertEquals(PaymentStatus.Idle, repo.paymentStatus.value)
    }

    @Test
    fun `when backend verification returns false, engine does not finalize and status becomes TransactionFailed`() = runTest {
        val api = FakePaymentApi().apply {
            verifyPurchaseResponse = VerifyPurchaseResponseDto(verified = false)
        }
        val engine = FakePaymentEngine(FakePaymentEngine.PurchaseMode.NON_CONSUMABLE)
        val repo = createRepository(engine, api, backgroundScope)

        repo.onPaymentEvent(
            PaymentEvent.Purchased(
                ProductPurchase(
                    token = "tok_bad",
                    productIds = listOf("remove_ads"),
                    isAcknowledged = false,
                    obfuscatedAccountId = "user_1",
                ),
            ),
        )

        assertEquals(PaymentStatus.Failed(PaymentError.TransactionFailed), repo.paymentStatus.value)
        assertTrue(engine.finalizedTokens.isEmpty())
    }

    @Test
    fun `when engine finalizePurchase fails after backend verification, status becomes Failed`() = runTest {
        val api = FakePaymentApi().apply {
            verifyPurchaseResponse = VerifyPurchaseResponseDto(verified = true, ownedProductIds = listOf("remove_ads"))
        }
        val engine = FakePaymentEngine(FakePaymentEngine.PurchaseMode.NON_CONSUMABLE).apply {
            finalizeResult = Result.failure(BillingException(BillingError.BillingUnavailable))
        }
        val repo = createRepository(engine, api, backgroundScope)

        repo.onPaymentEvent(
            PaymentEvent.Purchased(
                ProductPurchase(
                    token = "tok_unack",
                    productIds = listOf("remove_ads"),
                    isAcknowledged = false,
                    obfuscatedAccountId = "user_1",
                ),
            ),
        )

        assertEquals(PaymentStatus.Failed(PaymentError.BillingUnavailable), repo.paymentStatus.value)
        assertEquals(setOf("remove_ads"), repo.entitlement.value.ownedProductIds)
    }

    @Test
    fun `clearSession resets state and disconnects engine`() = runTest {
        val api = FakePaymentApi().apply {
            entitlementResponse = EntitlementResponseDto(ownedProductIds = listOf("shine_pro"), balance = 10)
        }
        val engine = FakePaymentEngine()
        val repo = createRepository(engine, api, backgroundScope)

        repo.refreshEntitlementAndRecoverPurchases()
        assertEquals(setOf("shine_pro"), repo.entitlement.value.ownedProductIds)

        repo.clearSession()

        assertTrue(repo.products.value.isEmpty())
        assertEquals(PaymentEntitlement(), repo.entitlement.value)
        assertEquals(PaymentStatus.Idle, repo.paymentStatus.value)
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
