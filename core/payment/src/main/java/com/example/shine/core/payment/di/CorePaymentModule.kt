package com.example.shine.core.payment.di

import com.example.shine.core.payment.engine.PaymentEngine
import com.example.shine.core.payment.engine.SubscriptionPurchaseEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CorePaymentModule {

    @Binds
    @Singleton
    internal abstract fun bindPaymentEngine(
        impl: SubscriptionPurchaseEngine,
    ): PaymentEngine
}
