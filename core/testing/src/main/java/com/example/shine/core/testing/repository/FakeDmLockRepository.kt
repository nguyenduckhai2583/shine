package com.example.shine.core.testing.repository

import com.example.shine.core.data.repository.DmLockRepository
import com.example.shine.core.model.BiometricAvailability
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeDmLockRepository(
    initialEnabled: Boolean = false,
    initialAvailability: BiometricAvailability = BiometricAvailability.AVAILABLE,
) : DmLockRepository {

    private val _isDmLockEnabled = MutableStateFlow(initialEnabled)
    override val isDmLockEnabled: Flow<Boolean> = _isDmLockEnabled

    var availability: BiometricAvailability = initialAvailability

    override suspend fun checkAvailability(): BiometricAvailability = availability

    override suspend fun setDmLockEnabled(enabled: Boolean) {
        _isDmLockEnabled.value = enabled
    }
}
