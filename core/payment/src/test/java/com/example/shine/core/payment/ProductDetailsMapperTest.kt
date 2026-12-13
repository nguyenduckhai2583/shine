package com.example.shine.core.payment

import com.android.billingclient.api.ProductDetails
import com.example.shine.core.payment.mapper.findOneTimeOfferToken
import com.example.shine.core.payment.mapper.findSubscriptionOfferToken
import com.example.shine.core.payment.mapper.selectPreferredOffer
import com.example.shine.core.payment.mapper.toOneTimeProductInfo
import com.example.shine.core.payment.mapper.toSubscriptionProductInfos
import com.example.shine.core.payment.model.ProductInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class ProductDetailsMapperTest {

    @Test
    fun `toOneTimeProductInfo maps PBL 9 offer list including offerToken accurately`() {
        val offer = mock(ProductDetails.OneTimePurchaseOfferDetails::class.java).apply {
            `when`(formattedPrice).thenReturn("25.000 ₫")
            `when`(offerToken).thenReturn("ot_offer_1")
        }
        val details = mock(ProductDetails::class.java).apply {
            `when`(productId).thenReturn("coins_100")
            `when`(name).thenReturn("100 Coins")
            `when`(description).thenReturn("Coin pack")
            `when`(oneTimePurchaseOfferDetailsList).thenReturn(listOf(offer))
        }

        val mapped = details.toOneTimeProductInfo()

        assertEquals(
            ProductInfo.OneTime(
                productId = "coins_100",
                title = "100 Coins",
                description = "Coin pack",
                formattedPrice = "25.000 ₫",
                offerToken = "ot_offer_1",
            ),
            mapped,
        )
        assertEquals("coins_100", mapped?.id)
    }

    @Test
    fun `toOneTimeProductInfo returns null when offer details are missing`() {
        val details = mock(ProductDetails::class.java).apply {
            `when`(productId).thenReturn("coins_100")
            `when`(oneTimePurchaseOfferDetailsList).thenReturn(null)
            `when`(oneTimePurchaseOfferDetails).thenReturn(null)
        }

        assertNull(details.toOneTimeProductInfo())
    }

    @Test
    fun `findOneTimeOfferToken resolves offerToken from PBL 9 list or returns null when missing`() {
        val offer = mock(ProductDetails.OneTimePurchaseOfferDetails::class.java).apply {
            `when`(offerToken).thenReturn("ot_offer_1")
        }
        val details = mock(ProductDetails::class.java).apply {
            `when`(oneTimePurchaseOfferDetailsList).thenReturn(listOf(offer))
        }
        val emptyDetails = mock(ProductDetails::class.java).apply {
            `when`(oneTimePurchaseOfferDetailsList).thenReturn(null)
            `when`(oneTimePurchaseOfferDetails).thenReturn(null)
        }

        assertEquals("ot_offer_1", details.findOneTimeOfferToken())
        assertNull(emptyDetails.findOneTimeOfferToken())
    }

    @Test
    fun `selectPreferredOffer prioritizes free trial over intro and base offers`() {
        val baseOffer = fakeOffer(
            basePlanId = "monthly",
            offerId = null,
            offerToken = "tok_base",
            phases = listOf(fakePhase("99.000 ₫", 99_000_000_000L, "P1M")),
        )
        val introOffer = fakeOffer(
            basePlanId = "monthly",
            offerId = "intro-50",
            offerToken = "tok_intro",
            phases = listOf(
                fakePhase("49.000 ₫", 49_000_000_000L, "P1M"),
                fakePhase("99.000 ₫", 99_000_000_000L, "P1M"),
            ),
        )
        val freeTrialOffer = fakeOffer(
            basePlanId = "monthly",
            offerId = "free-7d",
            offerToken = "tok_trial",
            phases = listOf(
                fakePhase("0 ₫", 0L, "P7D"),
                fakePhase("99.000 ₫", 99_000_000_000L, "P1M"),
            ),
        )

        assertEquals(freeTrialOffer, selectPreferredOffer(listOf(baseOffer, introOffer, freeTrialOffer)))
        assertEquals(introOffer, selectPreferredOffer(listOf(baseOffer, introOffer)))
        assertEquals(baseOffer, selectPreferredOffer(listOf(baseOffer)))
        assertNull(selectPreferredOffer(emptyList()))
    }

    @Test
    fun `findSubscriptionOfferToken filters by basePlanId and prefers trial offer`() {
        val monthlyBase = fakeOffer(
            basePlanId = "monthly",
            offerId = null,
            offerToken = "tok_m_base",
            phases = listOf(fakePhase("99.000 ₫", 99_000_000_000L, "P1M")),
        )
        val monthlyTrial = fakeOffer(
            basePlanId = "monthly",
            offerId = "trial-7d",
            offerToken = "tok_m_trial",
            phases = listOf(
                fakePhase("0 ₫", 0L, "P7D"),
                fakePhase("99.000 ₫", 99_000_000_000L, "P1M"),
            ),
        )
        val yearlyBase = fakeOffer(
            basePlanId = "yearly",
            offerId = null,
            offerToken = "tok_y_base",
            phases = listOf(fakePhase("799.000 ₫", 799_000_000_000L, "P1Y")),
        )
        val details = mock(ProductDetails::class.java).apply {
            `when`(subscriptionOfferDetails).thenReturn(listOf(monthlyBase, monthlyTrial, yearlyBase))
        }

        assertEquals("tok_m_trial", details.findSubscriptionOfferToken("monthly"))
        assertEquals("tok_y_base", details.findSubscriptionOfferToken("yearly"))
        assertEquals("tok_m_trial", details.findSubscriptionOfferToken(null))
        assertNull(details.findSubscriptionOfferToken("weekly"))
    }

    @Test
    fun `toSubscriptionProductInfos groups by basePlan and extracts trial and price`() {
        val monthlyBase = fakeOffer(
            basePlanId = "monthly",
            offerId = null,
            offerToken = "tok_m_base",
            phases = listOf(fakePhase("99.000 ₫", 99_000_000_000L, "P1M")),
        )
        val monthlyTrial = fakeOffer(
            basePlanId = "monthly",
            offerId = "trial-7d",
            offerToken = "tok_m_trial",
            phases = listOf(
                fakePhase("0 ₫", 0L, "P7D"),
                fakePhase("99.000 ₫", 99_000_000_000L, "P1M"),
            ),
        )
        val yearlyBase = fakeOffer(
            basePlanId = "yearly",
            offerId = null,
            offerToken = "tok_y_base",
            phases = listOf(fakePhase("799.000 ₫", 799_000_000_000L, "P1Y")),
        )

        val details = mock(ProductDetails::class.java).apply {
            `when`(productId).thenReturn("shine_pro")
            `when`(name).thenReturn("Shine Pro")
            `when`(description).thenReturn("All premium features")
            `when`(subscriptionOfferDetails).thenReturn(listOf(monthlyBase, monthlyTrial, yearlyBase))
        }

        val products = details.toSubscriptionProductInfos()

        assertEquals(2, products.size)
        assertEquals(
            ProductInfo.Subscription(
                productId = "shine_pro",
                basePlanId = "monthly",
                offerId = "trial-7d",
                offerToken = "tok_m_trial",
                title = "Shine Pro",
                description = "All premium features",
                formattedPrice = "99.000 ₫",
                billingPeriod = "P1M",
                freeTrialPeriod = "P7D",
            ),
            products[0],
        )
        assertEquals("shine_pro:monthly", products[0].id)

        assertEquals(
            ProductInfo.Subscription(
                productId = "shine_pro",
                basePlanId = "yearly",
                offerId = null,
                offerToken = "tok_y_base",
                title = "Shine Pro",
                description = "All premium features",
                formattedPrice = "799.000 ₫",
                billingPeriod = "P1Y",
                freeTrialPeriod = null,
            ),
            products[1],
        )
        assertEquals("shine_pro:yearly", products[1].id)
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
        billingPeriod: String,
    ): ProductDetails.PricingPhase = mock(ProductDetails.PricingPhase::class.java).apply {
        `when`(this.formattedPrice).thenReturn(formattedPrice)
        `when`(this.priceAmountMicros).thenReturn(amountMicros)
        `when`(this.billingPeriod).thenReturn(billingPeriod)
    }
}
