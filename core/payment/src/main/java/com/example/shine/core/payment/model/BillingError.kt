package com.example.shine.core.payment.model

/**
 * Low-level billing error categories mapped from Google Play Billing response codes.
 */
sealed interface BillingError {
    data object BillingUnavailable : BillingError
    data object ProductUnavailable : BillingError
    data object TransactionFailed : BillingError
}

class BillingException(
    val error: BillingError,
) : Exception(error::class.simpleName)
