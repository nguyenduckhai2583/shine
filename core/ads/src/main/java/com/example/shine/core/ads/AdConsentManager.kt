package com.example.shine.core.ads

import android.app.Activity
import android.content.Context
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

interface AdConsentManager {
    val canRequestAds: StateFlow<Boolean>
    val isPrivacyOptionsRequired: StateFlow<Boolean>

    fun gatherConsent(
        activity: Activity,
        onComplete: (errorMessage: String?) -> Unit = {},
    )

    fun showPrivacyOptionsForm(
        activity: Activity,
        onDismissed: (errorMessage: String?) -> Unit = {},
    )
}

@Singleton
internal class DefaultAdConsentManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val adsInitializer: AdsInitializer,
) : AdConsentManager {

    private val consentInformation: ConsentInformation by lazy {
        UserMessagingPlatform.getConsentInformation(context)
    }

    private val _canRequestAds = MutableStateFlow(false)
    override val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    private val _isPrivacyOptionsRequired = MutableStateFlow(false)
    override val isPrivacyOptionsRequired: StateFlow<Boolean> =
        _isPrivacyOptionsRequired.asStateFlow()

    override fun gatherConsent(
        activity: Activity,
        onComplete: (errorMessage: String?) -> Unit,
    ) {
        syncState()
        val params = ConsentRequestParameters.Builder().build()
        consentInformation.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    syncState()
                    onComplete(formError?.message)
                }
            },
            { requestError ->
                syncState()
                onComplete(requestError.message)
            },
        )
    }

    override fun showPrivacyOptionsForm(
        activity: Activity,
        onDismissed: (errorMessage: String?) -> Unit,
    ) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
            syncState()
            onDismissed(formError?.message)
        }
    }

    private fun syncState() {
        val canRequest = consentInformation.canRequestAds()
        _canRequestAds.value = canRequest
        _isPrivacyOptionsRequired.value =
            consentInformation.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (canRequest) {
            adsInitializer.initialize()
        }
    }
}
