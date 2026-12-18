package com.example.shine.core.domain

import com.example.shine.core.data.repository.PaymentRepository
import com.example.shine.core.model.PaymentEntitlement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

internal fun PaymentEntitlement.isAdFree(): Boolean = ownedProductIds.isNotEmpty()

interface ObserveShouldShowAdsUseCase {
    operator fun invoke(): Flow<Boolean>
}

class ObserveShouldShowAdsUseCaseImpl @Inject constructor(
    private val paymentRepository: PaymentRepository,
) : ObserveShouldShowAdsUseCase {
    override operator fun invoke(): Flow<Boolean> =
        paymentRepository.entitlement
            .map { entitlement -> !entitlement.isAdFree() }
            .distinctUntilChanged()
}
