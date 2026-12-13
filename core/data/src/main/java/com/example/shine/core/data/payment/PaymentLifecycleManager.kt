package com.example.shine.core.data.payment

import com.example.shine.core.common.di.ApplicationScope
import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.core.common.util.AppLifecycleMonitor
import com.example.shine.core.data.repository.PaymentRepository
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.payment.engine.PaymentEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class PaymentLifecycleManager @Inject constructor(
    private val sessionLocalDataSource: SessionLocalDataSource,
    private val appLifecycleMonitor: AppLifecycleMonitor,
    private val paymentEngine: PaymentEngine,
    private val paymentRepository: PaymentRepository,
    private val paymentEventHandler: PaymentEventHandler,
    @ApplicationScope private val scope: CoroutineScope,
) : AppStartupTask {
    private var lifecycleJob: Job? = null

    override fun start() {
        if (lifecycleJob?.isActive == true) return

        lifecycleJob = scope.launch {
            sessionLocalDataSource.session
                .map { session ->
                    val token = session?.token?.takeIf(String::isNotBlank) ?: return@map null
                    token.let { session.user?.id?.takeIf(String::isNotBlank) }
                }
                .distinctUntilChanged()
                .collectLatest { userId ->
                    userId ?: return@collectLatest

                    try {
                        coroutineScope {
                            launch {
                                paymentEngine.events.collect(paymentEventHandler::onPaymentEvent)
                            }
                            appLifecycleMonitor.isInForeground
                                .filter { it }
                                .collect {
                                    paymentRepository.refreshEntitlementAndRecoverPurchases()
                                }
                        }
                    } finally {
                        paymentRepository.clearSession()
                    }
                }
        }
    }

    fun stop() {
        lifecycleJob?.cancel()
        lifecycleJob = null
    }
}
