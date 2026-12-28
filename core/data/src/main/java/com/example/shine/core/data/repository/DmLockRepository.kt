package com.example.shine.core.data.repository

import com.example.shine.core.model.BiometricAvailability
import kotlinx.coroutines.flow.Flow

interface DmLockRepository {
    val isDmLockEnabled: Flow<Boolean>

    suspend fun checkAvailability(): BiometricAvailability

    suspend fun setDmLockEnabled(enabled: Boolean)
}
