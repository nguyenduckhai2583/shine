package com.example.shine.core.payment.mapper

import com.android.billingclient.api.ProductDetails
import com.example.shine.core.payment.model.ProductInfo

internal fun ProductDetails.toOneTimeProductInfo(): ProductInfo.OneTime? {
    val offer = oneTimePurchaseOfferDetailsList?.firstOrNull()
        ?: oneTimePurchaseOfferDetails
        ?: return null

    return ProductInfo.OneTime(
        productId = productId,
        title = name,
        description = description,
        formattedPrice = offer.formattedPrice,
        offerToken = offer.offerToken,
    )
}

internal fun ProductDetails.toSubscriptionProductInfos(): List<ProductInfo.Subscription> {
    val offersByBasePlan = subscriptionOfferDetails.orEmpty().groupBy { it.basePlanId }
    return offersByBasePlan.mapNotNull { (basePlanId, offers) ->
        val selectedOffer = selectPreferredOffer(offers)
        val phases = selectedOffer?.pricingPhases?.pricingPhaseList
        val recurringPhase = phases?.lastOrNull()
        if ((selectedOffer == null) || (recurringPhase == null)) {
            return@mapNotNull null
        }

        val freeTrialPeriod = phases.firstOrNull { it.priceAmountMicros == 0L }?.billingPeriod

        ProductInfo.Subscription(
            productId = productId,
            basePlanId = basePlanId,
            offerId = selectedOffer.offerId,
            offerToken = selectedOffer.offerToken,
            title = name,
            description = description,
            formattedPrice = recurringPhase.formattedPrice,
            billingPeriod = recurringPhase.billingPeriod,
            freeTrialPeriod = freeTrialPeriod,
        )
    }
}

internal fun ProductDetails.findOneTimeOfferToken(): String? =
    (oneTimePurchaseOfferDetailsList?.firstOrNull() ?: oneTimePurchaseOfferDetails)?.offerToken

internal fun ProductDetails.findSubscriptionOfferToken(basePlanId: String?): String? {
    val offers = subscriptionOfferDetails.orEmpty()
    val matchingOffers = if (basePlanId.isNullOrBlank()) {
        offers
    } else {
        offers.filter { it.basePlanId == basePlanId }
    }
    return selectPreferredOffer(matchingOffers)?.offerToken
}

internal fun selectPreferredOffer(
    offers: List<ProductDetails.SubscriptionOfferDetails>,
): ProductDetails.SubscriptionOfferDetails? =
    offers.firstOrNull { offer ->
        offer.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L }
    } ?: offers.firstOrNull { it.offerId != null } ?: offers.firstOrNull()
