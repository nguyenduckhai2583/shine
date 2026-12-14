package com.example.shine.core.payment.di

import android.content.Context
import com.example.shine.core.payment.engine.DefaultPlayBillingClient
import com.example.shine.core.payment.engine.PaymentEngine
import com.example.shine.core.payment.engine.PlayBillingClient
import com.example.shine.core.payment.engine.SubscriptionPurchaseEngine
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
internal abstract class PaymentModule {

    @Binds
    abstract fun bindPaymentEngine(
        impl: SubscriptionPurchaseEngine,
    ): PaymentEngine

    companion object {
        @Provides
        @Singleton
        fun providePlayBillingClient(
            @ApplicationContext context: Context,
        ): PlayBillingClient = DefaultPlayBillingClient(context)
    }
}
