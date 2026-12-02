package com.example.shine.core.payment.engine

import android.app.Activity
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.ProductDetails
import com.example.shine.core.model.BillingUpdate
import com.example.shine.core.model.PaymentError
import com.example.shine.core.model.PaymentException
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PlayPurchase
import kotlinx.coroutines.flow.Flow

internal abstract class OneTimePurchaseEngine(
    protected val client: PlayBillingClient,
) : PaymentEngine {

    override val updates: Flow<BillingUpdate> = client.updates

    override suspend fun queryProducts(productIds: List<String>): Result<List<PaymentProduct>> =
        client.queryProductDetails(BillingClient.ProductType.INAPP, productIds)
            .map { list -> list.mapNotNull { it.toOneTimeProduct() } }

    override suspend fun queryActivePurchases(): Result<List<PlayPurchase>> =
        client.queryPurchases(BillingClient.ProductType.INAPP)

    override suspend fun launchPurchase(
        activity: Activity,
        product: PaymentProduct,
        obfuscatedUserId: String,
    ): Result<Unit> {
        if (product !is PaymentProduct.OneTime) {
            return Result.failure(PaymentException(PaymentError.ProductUnavailable))
        }

        return client.launchBillingFlow(
            activity = activity,
            productId = product.productId,
            obfuscatedUserId = obfuscatedUserId,
            configureProductParams = {
                product.offerToken?.takeIf(String::isNotBlank)?.let(::setOfferToken)
            },
        )
    }

    override fun disconnect() {
        client.disconnect()
    }
}

internal fun ProductDetails.toOneTimeProduct(): PaymentProduct.OneTime? {
    val offer = oneTimePurchaseOfferDetailsList?.firstOrNull()
        ?: oneTimePurchaseOfferDetails
        ?: return null

    return PaymentProduct.OneTime(
        productId = productId,
        title = name,
        description = description,
        formattedPrice = offer.formattedPrice,
        priceAmountMicros = offer.priceAmountMicros,
        currencyCode = offer.priceCurrencyCode,
        offerToken = offer.offerToken,
    )
}
