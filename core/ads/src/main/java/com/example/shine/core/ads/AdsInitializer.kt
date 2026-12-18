package com.example.shine.core.ads

import android.content.Context
import com.example.shine.core.ads.model.AdMobConfig
import com.example.shine.core.common.di.ApplicationScope
import com.example.shine.core.common.di.IoDispatcher
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

interface AdsInitializer {
    val isInitialized: StateFlow<Boolean>
    fun initialize()
}

@Singleton
internal open class DefaultAdsInitializer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val config: AdMobConfig,
    @ApplicationScope private val applicationScope: CoroutineScope,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AdsInitializer {

    private val isInitializeCalled = AtomicBoolean(false)

    private val _isInitialized = MutableStateFlow(false)
    override val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    override fun initialize() {
        if (isInitializeCalled.getAndSet(true)) return

        applicationScope.launch(ioDispatcher) {
            val testIds = if (config.isDebug) config.testDeviceIds else emptyList()
            startMobileAdsSdk(testIds)
        }
    }

    protected open fun startMobileAdsSdk(testDeviceIds: List<String>) {
        if (testDeviceIds.isNotEmpty()) {
            val requestConfig = RequestConfiguration.Builder()
                .setTestDeviceIds(testDeviceIds)
                .build()
            MobileAds.setRequestConfiguration(requestConfig)
        }
        MobileAds.initialize(context) {
            onSdkInitialized()
        }
    }

    protected fun onSdkInitialized() {
        _isInitialized.value = true
    }
}
