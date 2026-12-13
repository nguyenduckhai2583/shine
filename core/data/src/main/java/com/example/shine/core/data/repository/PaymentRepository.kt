package com.example.shine.core.data.repository

import android.app.Activity
import com.example.shine.core.model.PaymentEntitlement
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PaymentStatus
import kotlinx.coroutines.flow.StateFlow

interface PaymentRepository {
    val products: StateFlow<List<PaymentProduct>>
    val entitlement: StateFlow<PaymentEntitlement>
    val paymentStatus: StateFlow<PaymentStatus>

    suspend fun loadCatalog(): Result<Unit>

    suspend fun purchase(
        activity: Activity,
        product: PaymentProduct,
    )

    /**
     * Fetches authoritative entitlement from Backend ("Trust BE Only") and silently recovers
     * any interrupted/unacknowledged Play Store purchases belonging to the authenticated user.
     */
    suspend fun refreshEntitlementAndRecoverPurchases(): Result<Unit>

    fun clearPaymentStatus()

    fun clearSession()
}
