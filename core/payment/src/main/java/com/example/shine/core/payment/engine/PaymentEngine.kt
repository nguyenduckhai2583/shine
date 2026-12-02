package com.example.shine.core.payment.engine

import android.app.Activity
import com.example.shine.core.model.BillingUpdate
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PaymentType
import com.example.shine.core.model.PlayPurchase
import kotlinx.coroutines.flow.Flow

interface PaymentEngine {
    val type: PaymentType
    val updates: Flow<BillingUpdate>

    suspend fun queryProducts(productIds: List<String>): Result<List<PaymentProduct>>

    suspend fun queryActivePurchases(): Result<List<PlayPurchase>>

    suspend fun launchPurchase(
        activity: Activity,
        product: PaymentProduct,
        obfuscatedUserId: String,
    ): Result<Unit>

    fun needsFinalization(purchase: PlayPurchase): Boolean

    suspend fun finalizePurchase(purchase: PlayPurchase): Result<Unit>

    fun disconnect()
}
