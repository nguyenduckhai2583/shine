package com.example.shine.core.payment

import android.app.Activity
import android.text.TextUtils
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingFlowParams.ProductDetailsParams.SubscriptionProductReplacementParams
import com.android.billingclient.api.ProductDetails
import com.example.shine.core.model.PaymentError
import com.example.shine.core.model.PaymentException
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PlayPurchase
import com.example.shine.core.payment.engine.SubscriptionPurchaseEngine
import com.example.shine.core.payment.engine.SubscriptionReplacement
import com.example.shine.core.payment.engine.resolveSubscriptionReplacement
import com.example.shine.core.payment.engine.selectPreferredOffer
import com.example.shine.core.payment.engine.toSubscriptionProducts
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

class SubscriptionPurchaseEngineTest {

    private val client = FakePlayBillingClient()
    private val engine = SubscriptionPurchaseEngine(client)

    private val subscriptionProduct = PaymentProduct.Subscription(
        productId = "shine_pro",
        basePlanId = "yearly",
        offerId = null,
        offerToken = "tok_yearly",
        title = "Shine Pro",
        description = "Yearly plan",
        formattedPrice = "799.000 ₫",
        priceAmountMicros = 799_000_000_000L,
        currencyCode = "VND",
        billingPeriod = "P1Y",
    )

    @Test
    fun launchPurchase_withNonSubscriptionProduct_failsWithProductUnavailable() = runTest {
        val oneTime = PaymentProduct.OneTime(
            productId = "coins_100",
            title = "Coins",
            description = "Pack",
            formattedPrice = "25.000 ₫",
            priceAmountMicros = 25_000_000_000L,
            currencyCode = "VND",
        )

        val result = engine.launchPurchase(mock(Activity::class.java), oneTime, "user_1")

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull() as PaymentException
        assertEquals(PaymentError.ProductUnavailable, exception.error)
        assertTrue(client.queriedProductTypes.isEmpty())
        assertNull(client.lastLaunchedProductId)
    }

    @Test
    fun launchPurchase_whenQueryActivePurchasesFails_abortsWithoutLaunchingFlow() = runTest {
        client.purchasesResult = Result.failure(PaymentException(PaymentError.BillingUnavailable))

        val result = engine.launchPurchase(
            activity = mock(Activity::class.java),
            product = subscriptionProduct,
            obfuscatedUserId = "user_1",
        )

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull() as PaymentException
        assertEquals(PaymentError.BillingUnavailable, exception.error)
        assertEquals(listOf(BillingClient.ProductType.SUBS), client.queriedProductTypes)
        assertNull(client.lastLaunchedProductId)
    }

    @Test
    fun launchPurchase_withActiveSubscription_configuresReplacementAndOldPurchaseToken() = runTest {
        val activeMonthly = PlayPurchase(
            token = "tok_monthly_old",
            productIds = listOf("shine_pro"),
            isAcknowledged = true,
            isPending = false,
            obfuscatedAccountId = "user_1",
        )
        client.purchasesResult = Result.success(listOf(activeMonthly))

        val result = engine.launchPurchase(mock(Activity::class.java), subscriptionProduct, "user_1")

        assertTrue(result.isSuccess)
        assertEquals("shine_pro", client.lastLaunchedProductId)
        assertEquals("user_1", client.lastObfuscatedUserId)

        val productBuilder = mock(BillingFlowParams.ProductDetailsParams.Builder::class.java)
        client.lastProductConfigBlock!!.invoke(productBuilder, mock(ProductDetails::class.java))

        val replacementCaptor = ArgumentCaptor.forClass(SubscriptionProductReplacementParams::class.java)
        verify(productBuilder).setOfferToken("tok_yearly")
        verify(productBuilder).setSubscriptionProductReplacementParams(replacementCaptor.capture())
        assertEquals("shine_pro", replacementCaptor.value.oldProductId)
        assertEquals(
            SubscriptionProductReplacementParams.ReplacementMode.WITH_TIME_PRORATION,
            replacementCaptor.value.replacementMode,
        )

        mockStatic(TextUtils::class.java).use { textUtilsMock ->
            textUtilsMock.`when`<Boolean> { TextUtils.isEmpty(ArgumentMatchers.any()) }.thenAnswer { inv ->
                val seq = inv.getArgument<CharSequence?>(0)
                seq == null || seq.isEmpty()
            }
            val flowBuilder = mock(BillingFlowParams.Builder::class.java)
            client.lastFlowConfigBlock!!.invoke(flowBuilder)
            val updateCaptor = ArgumentCaptor.forClass(BillingFlowParams.SubscriptionUpdateParams::class.java)
            verify(flowBuilder).setSubscriptionUpdateParams(updateCaptor.capture())
            assertNotNull(updateCaptor.value)
        }
    }

    @Test
    fun selectPreferredOffer_prioritizesFreeTrialOverIntroAndBaseOffers() {
        val baseOffer = fakeOffer(
            basePlanId = "monthly",
            offerId = null,
            offerToken = "tok_base",
            phases = listOf(fakePhase("99.000 ₫", 99_000_000_000L, "VND", "P1M")),
        )
        val introOffer = fakeOffer(
            basePlanId = "monthly",
            offerId = "intro-50",
            offerToken = "tok_intro",
            phases = listOf(
                fakePhase("49.000 ₫", 49_000_000_000L, "VND", "P1M"),
                fakePhase("99.000 ₫", 99_000_000_000L, "VND", "P1M"),
            ),
        )
        val freeTrialOffer = fakeOffer(
            basePlanId = "monthly",
            offerId = "free-7d",
            offerToken = "tok_trial",
            phases = listOf(
                fakePhase("0 ₫", 0L, "VND", "P7D"),
                fakePhase("99.000 ₫", 99_000_000_000L, "VND", "P1M"),
            ),
        )

        assertEquals(freeTrialOffer, selectPreferredOffer(listOf(baseOffer, introOffer, freeTrialOffer)))
        assertEquals(introOffer, selectPreferredOffer(listOf(baseOffer, introOffer)))
        assertEquals(baseOffer, selectPreferredOffer(listOf(baseOffer)))
        assertNull(selectPreferredOffer(emptyList()))
    }

    @Test
    fun productDetails_toSubscriptionProducts_groupsByBasePlanAndExtractsTrialAndPrice() {
        val monthlyBase = fakeOffer(
            basePlanId = "monthly",
            offerId = null,
            offerToken = "tok_m_base",
            phases = listOf(fakePhase("99.000 ₫", 99_000_000_000L, "VND", "P1M")),
        )
        val monthlyTrial = fakeOffer(
            basePlanId = "monthly",
            offerId = "trial-7d",
            offerToken = "tok_m_trial",
            phases = listOf(
                fakePhase("0 ₫", 0L, "VND", "P7D"),
                fakePhase("99.000 ₫", 99_000_000_000L, "VND", "P1M"),
            ),
        )
        val yearlyBase = fakeOffer(
            basePlanId = "yearly",
            offerId = null,
            offerToken = "tok_y_base",
            phases = listOf(fakePhase("799.000 ₫", 799_000_000_000L, "VND", "P1Y")),
        )

        val details = mock(ProductDetails::class.java).apply {
            `when`(productId).thenReturn("shine_pro")
            `when`(name).thenReturn("Shine Pro")
            `when`(description).thenReturn("All premium features")
            `when`(subscriptionOfferDetails).thenReturn(listOf(monthlyBase, monthlyTrial, yearlyBase))
        }

        val products = details.toSubscriptionProducts()

        assertEquals(2, products.size)
        assertEquals(
            PaymentProduct.Subscription(
                productId = "shine_pro",
                basePlanId = "monthly",
                offerId = "trial-7d",
                offerToken = "tok_m_trial",
                title = "Shine Pro",
                description = "All premium features",
                formattedPrice = "99.000 ₫",
                priceAmountMicros = 99_000_000_000L,
                currencyCode = "VND",
                billingPeriod = "P1M",
                freeTrialPeriod = "P7D",
            ),
            products[0],
        )
        assertEquals("shine_pro:monthly", products[0].id)

        assertEquals(
            PaymentProduct.Subscription(
                productId = "shine_pro",
                basePlanId = "yearly",
                offerId = null,
                offerToken = "tok_y_base",
                title = "Shine Pro",
                description = "All premium features",
                formattedPrice = "799.000 ₫",
                priceAmountMicros = 799_000_000_000L,
                currencyCode = "VND",
                billingPeriod = "P1Y",
                freeTrialPeriod = null,
            ),
            products[1],
        )
        assertEquals("shine_pro:yearly", products[1].id)
    }

    @Test
    fun resolveSubscriptionReplacement_selectsActiveNonPendingSubscriptionForUser() {
        val otherUserSub = PlayPurchase(
            token = "tok_other",
            productIds = listOf("shine_pro"),
            isAcknowledged = true,
            isPending = false,
            obfuscatedAccountId = "user_other",
        )
        val pendingSub = PlayPurchase(
            token = "tok_pending",
            productIds = listOf("shine_pro"),
            isAcknowledged = false,
            isPending = true,
            obfuscatedAccountId = "user_1",
        )
        val activeMonthly = PlayPurchase(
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
            SubscriptionReplacement(oldProductId = "shine_pro", oldPurchaseToken = "tok_monthly_1"),
            resolved,
        )
        assertNull(resolveSubscriptionReplacement(listOf(otherUserSub, pendingSub), "user_1"))
    }

    private fun fakeOffer(
        basePlanId: String,
        offerId: String?,
        offerToken: String,
        phases: List<ProductDetails.PricingPhase>,
    ): ProductDetails.SubscriptionOfferDetails {
        val pricingPhasesMock = mock(ProductDetails.PricingPhases::class.java).apply {
            `when`(pricingPhaseList).thenReturn(phases)
        }
        return mock(ProductDetails.SubscriptionOfferDetails::class.java).apply {
            `when`(this.basePlanId).thenReturn(basePlanId)
            `when`(this.offerId).thenReturn(offerId)
            `when`(this.offerToken).thenReturn(offerToken)
            `when`(pricingPhases).thenReturn(pricingPhasesMock)
        }
    }

    private fun fakePhase(
        formattedPrice: String,
        amountMicros: Long,
        currencyCode: String,
        billingPeriod: String,
    ): ProductDetails.PricingPhase = mock(ProductDetails.PricingPhase::class.java).apply {
        `when`(this.formattedPrice).thenReturn(formattedPrice)
        `when`(this.priceAmountMicros).thenReturn(amountMicros)
        `when`(this.priceCurrencyCode).thenReturn(currencyCode)
        `when`(this.billingPeriod).thenReturn(billingPeriod)
    }
}
