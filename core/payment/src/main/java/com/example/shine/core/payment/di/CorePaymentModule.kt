package com.example.shine.core.payment.di

import com.example.shine.core.payment.engine.DefaultPlayBillingClient
import com.example.shine.core.payment.engine.PaymentEngine
import com.example.shine.core.payment.engine.PlayBillingClient
import com.example.shine.core.payment.engine.SubscriptionPurchaseEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class CorePaymentModule {

    @Binds
    internal abstract fun bindPlayBillingClient(
        impl: DefaultPlayBillingClient,
    ): PlayBillingClient

    @Binds
    internal abstract fun bindPaymentEngine(
        impl: SubscriptionPurchaseEngine,
    ): PaymentEngine
}
