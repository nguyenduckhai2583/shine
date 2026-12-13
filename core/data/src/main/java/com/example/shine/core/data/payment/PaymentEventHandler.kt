package com.example.shine.core.data.payment

import com.example.shine.core.payment.model.PaymentEvent

internal fun interface PaymentEventHandler {
    suspend fun onPaymentEvent(event: PaymentEvent)
}
