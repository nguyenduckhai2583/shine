package com.example.shine.core.payment.engine

import android.app.Activity
import com.example.shine.core.payment.model.PaymentEvent
import com.example.shine.core.payment.model.ProductInfo
import com.example.shine.core.payment.model.ProductPurchase
import kotlinx.coroutines.flow.Flow

interface PaymentEngine {
    val events: Flow<PaymentEvent>

    suspend fun queryProducts(productIds: List<String>): Result<List<ProductInfo>>

    suspend fun queryActivePurchases(): Result<List<ProductPurchase>>

    suspend fun launchPurchase(
        activity: Activity,
        productId: String,
        obfuscatedUserId: String,
        basePlanId: String? = null,
    ): Result<Unit>

    fun needsFinalization(purchase: ProductPurchase): Boolean

    suspend fun finalizePurchase(purchase: ProductPurchase): Result<Unit>

    fun disconnect()
}
