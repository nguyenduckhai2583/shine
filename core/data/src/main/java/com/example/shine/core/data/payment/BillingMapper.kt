package com.example.shine.core.data.payment

import com.example.shine.core.model.PaymentError
import com.example.shine.core.model.PaymentProduct
import com.example.shine.core.payment.model.BillingError
import com.example.shine.core.payment.model.BillingException
import com.example.shine.core.payment.model.ProductInfo

internal fun ProductInfo.toDomain(): PaymentProduct = when (this) {
    is ProductInfo.OneTime -> PaymentProduct.OneTime(
        productId = productId,
        title = title,
        description = description,
        formattedPrice = formattedPrice,
    )

    is ProductInfo.Subscription -> PaymentProduct.Subscription(
        productId = productId,
        basePlanId = basePlanId,
        title = title,
        description = description,
        formattedPrice = formattedPrice,
        billingPeriod = billingPeriod,
        freeTrialPeriod = freeTrialPeriod,
    )
}

internal fun BillingError.toDomain(): PaymentError = when (this) {
    BillingError.BillingUnavailable -> PaymentError.BillingUnavailable
    BillingError.ProductUnavailable -> PaymentError.ProductUnavailable
    BillingError.TransactionFailed -> PaymentError.TransactionFailed
}

internal fun Throwable.toPaymentError(): PaymentError = when (this) {
    is BillingException -> error.toDomain()
    else -> PaymentError.TransactionFailed
}
