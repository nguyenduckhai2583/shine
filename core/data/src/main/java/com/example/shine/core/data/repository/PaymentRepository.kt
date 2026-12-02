package com.example.shine.core.data.repository

import android.app.Activity
import com.example.shine.core.model.BillingUpdate
import com.example.shine.core.model.PaymentEntitlement
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PaymentType
import com.example.shine.core.model.PurchaseStatus
import kotlinx.coroutines.flow.StateFlow

interface PaymentRepository {
    val paymentType: PaymentType
    val products: StateFlow<List<PaymentProduct>>
    val entitlement: StateFlow<PaymentEntitlement>
    val purchaseStatus: StateFlow<PurchaseStatus>

    suspend fun loadCatalog(): Result<Unit>

    suspend fun purchase(
        activity: Activity,
        product: PaymentProduct,
    )

    suspend fun onBillingUpdate(update: BillingUpdate)

    /**
     * Fetches authoritative entitlement from Backend ("Trust BE Only") and silently recovers
     * any interrupted/unacknowledged Play Store purchases belonging to the authenticated user.
     */
    suspend fun refreshEntitlementAndRecoverPurchases(): Result<Unit>

    fun clearPurchaseStatus()

    fun clearSession()
}
