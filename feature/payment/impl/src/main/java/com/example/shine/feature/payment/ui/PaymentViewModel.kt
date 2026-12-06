package com.example.shine.feature.payment.ui

import android.app.Activity
import androidx.lifecycle.viewModelScope
import com.example.shine.core.common.base.BaseViewModel
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.data.repository.PaymentRepository
import com.example.shine.core.model.PaymentEntitlement
import com.example.shine.core.model.PaymentError
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PaymentType
import com.example.shine.core.model.PurchaseStatus
import com.example.shine.feature.payment.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PaymentUiState(
    val paymentType: PaymentType,
    val isLoading: Boolean = false,
    val isProcessingPurchase: Boolean = false,
    val products: List<PaymentProduct> = emptyList(),
    val entitlement: PaymentEntitlement = PaymentEntitlement(),
    val userMessage: UiText? = null,
)

@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val paymentRepository: PaymentRepository,
) : BaseViewModel() {

    private val isLoading = MutableStateFlow(false)
    private val loadError = MutableStateFlow<UiText?>(null)
    private var loadJob: Job? = null

    val uiState: StateFlow<PaymentUiState> = combine(
        isLoading,
        loadError,
        paymentRepository.products,
        paymentRepository.entitlement,
        paymentRepository.purchaseStatus,
    ) { loading, transientError, products, entitlement, purchaseStatus ->
        PaymentUiState(
            paymentType = paymentRepository.paymentType,
            isLoading = loading,
            isProcessingPurchase = purchaseStatus is PurchaseStatus.Verifying,
            products = products,
            entitlement = entitlement,
            userMessage = purchaseStatus.toUiTextOrNull() ?: transientError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PaymentUiState(
            paymentType = paymentRepository.paymentType,
            isLoading = true,
        ),
    )

    init {
        load()
    }

    fun load() {
        if (loadJob?.isActive == true) return
        isLoading.value = true
        loadError.value = null
        loadJob = execute(
            task = { paymentRepository.loadCatalog() },
            onError = { loadError.value = it },
            onComplete = { isLoading.value = false },
        )
    }

    fun purchase(activity: Activity, product: PaymentProduct) {
        viewModelScope.launch {
            paymentRepository.purchase(activity = activity, product = product)
        }
    }

    fun onMessageShown() {
        loadError.value = null
        paymentRepository.clearPurchaseStatus()
    }

    private fun PurchaseStatus.toUiTextOrNull(): UiText? = when (this) {
        PurchaseStatus.Idle,
        is PurchaseStatus.Verifying,
        -> null

        is PurchaseStatus.Pending -> UiText.Resource(R.string.payment_purchase_pending, productId)
        is PurchaseStatus.Succeeded -> UiText.Resource(R.string.payment_purchase_success, productId)
        is PurchaseStatus.Failed -> error.toUiText()
    }

    private fun PaymentError.toUiText(): UiText = when (this) {
        PaymentError.BillingUnavailable -> UiText.Resource(R.string.payment_error_billing_unavailable)
        PaymentError.ProductUnavailable -> UiText.Resource(R.string.payment_error_product_unavailable)
        PaymentError.TransactionFailed -> UiText.Resource(R.string.payment_error_transaction_failed)
    }
}
