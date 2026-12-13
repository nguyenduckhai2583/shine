package com.example.shine.core.testing.repository

import android.app.Activity
import com.example.shine.core.data.repository.PaymentRepository
import com.example.shine.core.model.PaymentEntitlement
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PaymentStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakePaymentRepository : PaymentRepository {

    private val _products = MutableStateFlow<List<PaymentProduct>>(emptyList())
    override val products: StateFlow<List<PaymentProduct>> = _products.asStateFlow()

    private val _entitlement = MutableStateFlow(PaymentEntitlement())
    override val entitlement: StateFlow<PaymentEntitlement> = _entitlement.asStateFlow()

    private val _paymentStatus = MutableStateFlow<PaymentStatus>(PaymentStatus.Idle)
    override val paymentStatus: StateFlow<PaymentStatus> = _paymentStatus.asStateFlow()

    var loadCatalogResult: Result<Unit> = Result.success(Unit)
    var productsOnLoad: List<PaymentProduct>? = null
    var refreshResult: Result<Unit> = Result.success(Unit)

    val purchasedProducts = mutableListOf<PaymentProduct>()
    var refreshCalls: Int = 0
        private set
    var clearSessionCalls: Int = 0
        private set

    fun setEntitlement(value: PaymentEntitlement) {
        _entitlement.value = value
    }

    fun setPaymentStatus(status: PaymentStatus) {
        _paymentStatus.value = status
    }

    override suspend fun loadCatalog(): Result<Unit> {
        productsOnLoad?.let { _products.value = it }
        return loadCatalogResult
    }

    override suspend fun purchase(activity: Activity, product: PaymentProduct) {
        purchasedProducts += product
    }

    override suspend fun refreshEntitlementAndRecoverPurchases(): Result<Unit> {
        refreshCalls += 1
        return refreshResult
    }

    override fun clearPaymentStatus() {
        _paymentStatus.update { current ->
            (current as? PaymentStatus.Verifying) ?: PaymentStatus.Idle
        }
    }

    override fun clearSession() {
        clearSessionCalls += 1
        _products.value = emptyList()
        _entitlement.value = PaymentEntitlement()
        _paymentStatus.value = PaymentStatus.Idle
    }
}
