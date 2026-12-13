package com.example.shine.feature.payment

import android.app.Activity
import com.example.shine.core.model.PaymentEntitlement
import com.example.shine.core.model.PaymentError
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PaymentStatus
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
    fun catalogLoaded_onInit_exposesProductsAndEntitlement() = runTest {
        val loadedProduct = PaymentProduct.Subscription(
            productId = "shine_pro",
            basePlanId = "monthly",
            title = "Shine Pro",
            description = "Desc",
            formattedPrice = "99.000 ₫",
            billingPeriod = "P1M",
            freeTrialPeriod = "P7D",
        )
        val repo = FakePaymentRepository().apply {
            productsOnLoad = listOf(loadedProduct)
            setEntitlement(PaymentEntitlement(ownedProductIds = setOf("shine_pro"), balance = 0))
        }
        val viewModel = PaymentViewModel(repo)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(listOf(loadedProduct), state.products)
        assertEquals(setOf("shine_pro"), state.entitlement.ownedProductIds)
    }

    @Test
    fun paymentStatusChanges_updateProcessingFlagAndPaymentStatus() = runTest {
        val repo = FakePaymentRepository()
        val viewModel = PaymentViewModel(repo)
        backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

        repo.setPaymentStatus(PaymentStatus.Verifying("pack_small"))
        assertTrue(viewModel.uiState.value.isProcessingPurchase)
        assertEquals(PaymentStatus.Verifying("pack_small"), viewModel.uiState.value.paymentStatus)

        repo.setPaymentStatus(PaymentStatus.Succeeded("pack_small"))
        assertFalse(viewModel.uiState.value.isProcessingPurchase)
        assertEquals(PaymentStatus.Succeeded("pack_small"), viewModel.uiState.value.paymentStatus)

        viewModel.onMessageShown()
        assertEquals(PaymentStatus.Idle, viewModel.uiState.value.paymentStatus)
        assertNull(viewModel.uiState.value.loadError)

        repo.setPaymentStatus(PaymentStatus.Pending("pack_small"))
        assertEquals(PaymentStatus.Pending("pack_small"), viewModel.uiState.value.paymentStatus)

        repo.setPaymentStatus(PaymentStatus.Failed(PaymentError.BillingUnavailable))
        assertEquals(PaymentStatus.Failed(PaymentError.BillingUnavailable), viewModel.uiState.value.paymentStatus)

        repo.setPaymentStatus(PaymentStatus.Failed(PaymentError.ProductUnavailable))
        assertEquals(PaymentStatus.Failed(PaymentError.ProductUnavailable), viewModel.uiState.value.paymentStatus)

        repo.setPaymentStatus(PaymentStatus.Failed(PaymentError.TransactionFailed))
        assertEquals(PaymentStatus.Failed(PaymentError.TransactionFailed), viewModel.uiState.value.paymentStatus)
    }

    @Test
    fun purchase_whenTriggered_delegatesProductToRepository() = runTest {
        val product = PaymentProduct.Subscription(
            productId = "shine_pro",
            basePlanId = "yearly",
            title = "Shine Pro Yearly",
            description = "Yearly",
            formattedPrice = "799.000 ₫",
            billingPeriod = "P1Y",
        )
        val repo = FakePaymentRepository()
        val viewModel = PaymentViewModel(repo)
        val activity = mock(Activity::class.java)

        viewModel.purchase(activity, product)

        assertEquals(listOf(product), repo.purchasedProducts)
    }
}
