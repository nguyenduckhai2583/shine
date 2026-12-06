package com.example.shine.feature.payment

import android.app.Activity
import app.cash.turbine.test
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.model.PaymentEntitlement
import com.example.shine.core.model.PaymentError
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PaymentType
import com.example.shine.core.model.PurchaseStatus
import com.example.shine.core.testing.repository.FakePaymentRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.feature.payment.ui.PaymentViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

class PaymentViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `load exposes paymentType, products, and backend entitlement in single uiState`() = runTest {
        val loadedProduct = PaymentProduct.Subscription(
            productId = "shine_pro",
            basePlanId = "monthly",
            offerId = null,
            offerToken = "offer_m",
            title = "Shine Pro",
            description = "Desc",
            formattedPrice = "99.000 ₫",
            priceAmountMicros = 99_000_000_000L,
            currencyCode = "VND",
            billingPeriod = "P1M",
            freeTrialPeriod = "P7D",
        )
        val repo = FakePaymentRepository(PaymentType.SUBSCRIPTION).apply {
            productsOnLoad = listOf(loadedProduct)
            setEntitlement(PaymentEntitlement(ownedProductIds = setOf("shine_pro"), balance = 0))
        }
        val viewModel = PaymentViewModel(repo)

        viewModel.uiState.test {
            val state = expectMostRecentItem()
            assertEquals(PaymentType.SUBSCRIPTION, state.paymentType)
            assertFalse(state.isLoading)
            assertEquals(listOf(loadedProduct), state.products)
            assertEquals(setOf("shine_pro"), state.entitlement.ownedProductIds)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `purchaseStatus transitions drive isProcessingPurchase and userMessage in uiState`() = runTest {
        val repo = FakePaymentRepository(PaymentType.CONSUMABLE)
        val viewModel = PaymentViewModel(repo)

        viewModel.uiState.test {
            awaitItem()

            repo.setPurchaseStatus(PurchaseStatus.Verifying("pack_small"))
            val verifyingState = awaitItem()
            assertTrue(verifyingState.isProcessingPurchase)
            assertNull(verifyingState.userMessage)

            repo.setPurchaseStatus(PurchaseStatus.Succeeded("pack_small"))
            val succeededState = awaitItem()
            assertFalse(succeededState.isProcessingPurchase)
            assertEquals(
                UiText.Resource(R.string.payment_purchase_success, "pack_small"),
                succeededState.userMessage,
            )

            viewModel.onMessageShown()
            assertNull(awaitItem().userMessage)

            repo.setPurchaseStatus(PurchaseStatus.Pending("pack_small"))
            assertEquals(
                UiText.Resource(R.string.payment_purchase_pending, "pack_small"),
                awaitItem().userMessage,
            )

            repo.setPurchaseStatus(PurchaseStatus.Failed(PaymentError.BillingUnavailable))
            assertEquals(
                UiText.Resource(R.string.payment_error_billing_unavailable),
                awaitItem().userMessage,
            )

            repo.setPurchaseStatus(PurchaseStatus.Failed(PaymentError.ProductUnavailable))
            assertEquals(
                UiText.Resource(R.string.payment_error_product_unavailable),
                awaitItem().userMessage,
            )

            repo.setPurchaseStatus(PurchaseStatus.Failed(PaymentError.TransactionFailed))
            assertEquals(
                UiText.Resource(R.string.payment_error_transaction_failed),
                awaitItem().userMessage,
            )

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `purchase delegates selected product to repository`() = runTest {
        val product = PaymentProduct.Subscription(
            productId = "shine_pro",
            basePlanId = "yearly",
            offerId = null,
            offerToken = "offer_y",
            title = "Shine Pro Yearly",
            description = "Yearly",
            formattedPrice = "799.000 ₫",
            priceAmountMicros = 799_000_000_000L,
            currencyCode = "VND",
            billingPeriod = "P1Y",
        )
        val repo = FakePaymentRepository(PaymentType.SUBSCRIPTION)
        val viewModel = PaymentViewModel(repo)
        val activity = mock(Activity::class.java)

        viewModel.purchase(activity, product)

        assertEquals(listOf(product), repo.purchasedProducts)
    }
}
