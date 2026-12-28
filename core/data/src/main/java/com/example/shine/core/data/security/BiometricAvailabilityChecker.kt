package com.example.shine.core.data.security

import android.content.Context
import androidx.biometric.BiometricManager
import com.example.shine.core.model.BiometricAvailability
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

fun interface BiometricAvailabilityChecker {
    fun checkAvailability(): BiometricAvailability
}

@Singleton
class AndroidBiometricAvailabilityChecker @Inject constructor(
    @ApplicationContext private val context: Context,
) : BiometricAvailabilityChecker {

    override fun checkAvailability(): BiometricAvailability {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        return when (BiometricManager.from(context).canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NOT_ENROLLED
            else -> BiometricAvailability.UNAVAILABLE
        }
    }
}
