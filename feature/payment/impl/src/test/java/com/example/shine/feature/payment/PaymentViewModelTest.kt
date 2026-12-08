package com.example.shine.feature.payment

import android.app.Activity
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.model.PaymentEntitlement
import com.example.shine.core.model.PaymentError
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PaymentType
import com.example.shine.core.model.PurchaseStatus
import com.example.shine.core.testing.repository.FakePaymentRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.feature.payment.ui.PaymentViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock

@OptIn(ExperimentalCoroutinesApi::class)
class PaymentViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun catalogLoaded_onInit_exposesPaymentTypeProductsAndEntitlement() = runTest {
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
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertEquals(PaymentType.SUBSCRIPTION, state.paymentType)
        assertFalse(state.isLoading)
        assertEquals(listOf(loadedProduct), state.products)
        assertEquals(setOf("shine_pro"), state.entitlement.ownedProductIds)
    }

    @Test
    fun purchaseStatusChanges_updateProcessingFlagAndUserMessage() = runTest {
        val repo = FakePaymentRepository(PaymentType.CONSUMABLE)
        val viewModel = PaymentViewModel(repo)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        repo.setPurchaseStatus(PurchaseStatus.Verifying("pack_small"))
        assertTrue(viewModel.uiState.value.isProcessingPurchase)
        assertNull(viewModel.uiState.value.userMessage)

        repo.setPurchaseStatus(PurchaseStatus.Succeeded("pack_small"))
        assertFalse(viewModel.uiState.value.isProcessingPurchase)
        assertEquals(
            UiText.Resource(R.string.payment_purchase_success, "pack_small"),
            viewModel.uiState.value.userMessage,
        )

        viewModel.onMessageShown()
        assertNull(viewModel.uiState.value.userMessage)

        repo.setPurchaseStatus(PurchaseStatus.Pending("pack_small"))
        assertEquals(
            UiText.Resource(R.string.payment_purchase_pending, "pack_small"),
            viewModel.uiState.value.userMessage,
        )

        repo.setPurchaseStatus(PurchaseStatus.Failed(PaymentError.BillingUnavailable))
        assertEquals(
            UiText.Resource(R.string.payment_error_billing_unavailable),
            viewModel.uiState.value.userMessage,
        )

        repo.setPurchaseStatus(PurchaseStatus.Failed(PaymentError.ProductUnavailable))
        assertEquals(
            UiText.Resource(R.string.payment_error_product_unavailable),
            viewModel.uiState.value.userMessage,
        )

        repo.setPurchaseStatus(PurchaseStatus.Failed(PaymentError.TransactionFailed))
        assertEquals(
            UiText.Resource(R.string.payment_error_transaction_failed),
            viewModel.uiState.value.userMessage,
        )
    }

    @Test
    fun purchase_whenTriggered_delegatesProductToRepository() = runTest {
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
