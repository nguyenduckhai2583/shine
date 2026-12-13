package com.example.shine.core.payment.mapper

import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingResult
import com.example.shine.core.payment.model.BillingError
import com.example.shine.core.payment.model.BillingException

internal fun BillingResult.toError(): BillingError {
    when (onPurchasesUpdatedSubResponseCode) {
        BillingClient.OnPurchasesUpdatedSubResponseCode.USER_INELIGIBLE -> {
            return BillingError.ProductUnavailable
        }

        BillingClient.OnPurchasesUpdatedSubResponseCode.PAYMENT_DECLINED_DUE_TO_INSUFFICIENT_FUNDS -> {
            return BillingError.TransactionFailed
        }
    }

    return when (responseCode) {
        BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
        BillingClient.BillingResponseCode.FEATURE_NOT_SUPPORTED,
        -> BillingError.BillingUnavailable

        BillingClient.BillingResponseCode.ITEM_UNAVAILABLE -> BillingError.ProductUnavailable

        else -> BillingError.TransactionFailed
    }
}

internal fun BillingResult.toResult(): Result<Unit> =
    if (responseCode == BillingClient.BillingResponseCode.OK) {
        Result.success(Unit)
    } else {
        Result.failure(BillingException(toError()))
    }
