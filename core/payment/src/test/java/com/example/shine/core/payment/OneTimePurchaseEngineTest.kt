package com.example.shine.core.payment

import com.android.billingclient.api.ProductDetails
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.payment.engine.toOneTimeProduct
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class OneTimePurchaseEngineTest {

    @Test
    fun `toOneTimeProduct maps PBL 9 offer list including offerToken accurately`() {
        val offer = mock(ProductDetails.OneTimePurchaseOfferDetails::class.java).apply {
            `when`(formattedPrice).thenReturn("25.000 ₫")
            `when`(priceAmountMicros).thenReturn(25_000_000_000L)
            `when`(priceCurrencyCode).thenReturn("VND")
            `when`(offerToken).thenReturn("ot_offer_1")
        }
        val details = mock(ProductDetails::class.java).apply {
            `when`(productId).thenReturn("coins_100")
            `when`(name).thenReturn("100 Coins")
            `when`(description).thenReturn("Coin pack")
            `when`(oneTimePurchaseOfferDetailsList).thenReturn(listOf(offer))
        }

        val mapped = details.toOneTimeProduct()

        assertEquals(
            PaymentProduct.OneTime(
                productId = "coins_100",
                title = "100 Coins",
                description = "Coin pack",
                formattedPrice = "25.000 ₫",
                priceAmountMicros = 25_000_000_000L,
                currencyCode = "VND",
                offerToken = "ot_offer_1",
            ),
            mapped,
        )
        assertEquals("coins_100", mapped?.id)
    }

    @Test
    fun `toOneTimeProduct returns null when offer details are missing`() {
        val details = mock(ProductDetails::class.java).apply {
            `when`(productId).thenReturn("coins_100")
            `when`(oneTimePurchaseOfferDetailsList).thenReturn(null)
            `when`(oneTimePurchaseOfferDetails).thenReturn(null)
        }

        assertNull(details.toOneTimeProduct())
    }
}
