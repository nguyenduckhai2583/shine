package com.example.shine.core.payment.engine

import android.app.Activity
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingFlowParams.ProductDetailsParams.SubscriptionProductReplacementParams
import com.android.billingclient.api.ProductDetails
import com.example.shine.core.model.BillingUpdate
import com.example.shine.core.model.PaymentError
import com.example.shine.core.model.PaymentException
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.model.PaymentType
import com.example.shine.core.model.PlayPurchase
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class SubscriptionPurchaseEngine @Inject constructor(
    private val client: PlayBillingClient,
) : PaymentEngine {

    override val type: PaymentType = PaymentType.SUBSCRIPTION
    override val updates: Flow<BillingUpdate> get() = client.updates

    override suspend fun queryProducts(productIds: List<String>): Result<List<PaymentProduct>> =
        client.queryProductDetails(BillingClient.ProductType.SUBS, productIds)
            .map { list -> list.flatMap { it.toSubscriptionProducts() } }

    override suspend fun queryActivePurchases(): Result<List<PlayPurchase>> =
        client.queryPurchases(BillingClient.ProductType.SUBS)

    override suspend fun launchPurchase(
        activity: Activity,
        product: PaymentProduct,
        obfuscatedUserId: String,
    ): Result<Unit> {
        if (product !is PaymentProduct.Subscription) {
            return Result.failure(PaymentException(PaymentError.ProductUnavailable))
        }

        val activePurchases = queryActivePurchases().getOrElse { error ->
            return Result.failure(error)
        }
        val replacement = resolveSubscriptionReplacement(activePurchases, obfuscatedUserId)

        return client.launchBillingFlow(
            activity = activity,
            productId = product.productId,
            obfuscatedUserId = obfuscatedUserId,
            configureProductParams = {
                setOfferToken(product.offerToken)
                if (replacement != null) {
                    setSubscriptionProductReplacementParams(
                        SubscriptionProductReplacementParams.newBuilder()
                            .setOldProductId(replacement.oldProductId)
                            .setReplacementMode(
                                SubscriptionProductReplacementParams.ReplacementMode.WITH_TIME_PRORATION,
                            )
                            .build(),
                    )
                }
            },
            configureFlowParams = {
                if (replacement != null) {
                    setSubscriptionUpdateParams(
                        BillingFlowParams.SubscriptionUpdateParams.newBuilder()
                            .setOldPurchaseToken(replacement.oldPurchaseToken)
                            .build(),
                    )
                }
            },
        )
    }

    override fun needsFinalization(purchase: PlayPurchase): Boolean =
        !purchase.isPending && !purchase.isAcknowledged

    override suspend fun finalizePurchase(purchase: PlayPurchase): Result<Unit> =
        if (purchase.isAcknowledged) Result.success(Unit) else client.acknowledge(purchase.token)

    override fun disconnect() {
        client.disconnect()
    }
}

internal data class SubscriptionReplacement(
    val oldProductId: String,
    val oldPurchaseToken: String,
)

internal fun resolveSubscriptionReplacement(
    activePurchases: List<PlayPurchase>,
    obfuscatedUserId: String,
): SubscriptionReplacement? = activePurchases.firstNotNullOfOrNull { purchase ->
    val oldProductId = purchase.primaryProductId
    if (
        !purchase.isPending &&
        !oldProductId.isNullOrBlank() &&
        purchase.token.isNotBlank() &&
        purchase.belongsToUser(obfuscatedUserId)
    ) {
        SubscriptionReplacement(
            oldProductId = oldProductId,
            oldPurchaseToken = purchase.token,
        )
    } else {
        null
    }
}

internal fun ProductDetails.toSubscriptionProducts(): List<PaymentProduct.Subscription> {
    val offersByBasePlan = subscriptionOfferDetails.orEmpty().groupBy { it.basePlanId }
    return offersByBasePlan.mapNotNull { (basePlanId, offers) ->
        val selectedOffer = selectPreferredOffer(offers)
        val phases = selectedOffer?.pricingPhases?.pricingPhaseList
        val recurringPhase = phases?.lastOrNull()
        if (selectedOffer == null || recurringPhase == null) {
            return@mapNotNull null
        }

        val freeTrialPeriod = phases.firstOrNull { it.priceAmountMicros == 0L }?.billingPeriod

        PaymentProduct.Subscription(
            productId = productId,
            basePlanId = basePlanId,
            offerId = selectedOffer.offerId,
            offerToken = selectedOffer.offerToken,
            title = name,
            description = description,
            formattedPrice = recurringPhase.formattedPrice,
            priceAmountMicros = recurringPhase.priceAmountMicros,
            currencyCode = recurringPhase.priceCurrencyCode,
            billingPeriod = recurringPhase.billingPeriod,
            freeTrialPeriod = freeTrialPeriod,
        )
    }
}

internal fun selectPreferredOffer(
    offers: List<ProductDetails.SubscriptionOfferDetails>,
): ProductDetails.SubscriptionOfferDetails? {
    val freeTrialOffer = offers.firstOrNull { offer ->
        offer.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L }
    }
    if (freeTrialOffer != null) return freeTrialOffer

    val introOffer = offers.firstOrNull { it.offerId != null }
    if (introOffer != null) return introOffer

    return offers.firstOrNull()
}
