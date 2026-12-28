package com.example.shine.core.data.di

import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.core.data.lock.DefaultDmLockManager
import com.example.shine.core.data.lock.DmLockManager
import com.example.shine.core.data.payment.PaymentEventHandler
import com.example.shine.core.data.payment.PaymentLifecycleManager
import com.example.shine.core.data.repository.AlarmRepository
import com.example.shine.core.data.repository.AlarmRepositoryImpl
import com.example.shine.core.data.repository.AuthRepository
import com.example.shine.core.data.repository.AuthRepositoryImpl
import com.example.shine.core.data.repository.ChannelRepository
import com.example.shine.core.data.repository.ChannelRepositoryImpl
import com.example.shine.core.data.repository.ConversationSettingRepository
import com.example.shine.core.data.repository.ConversationSettingRepositoryImpl
import com.example.shine.core.data.repository.DirectMessageRepository
import com.example.shine.core.data.repository.DirectMessageRepositoryImpl
import com.example.shine.core.data.repository.DmLockRepository
import com.example.shine.core.data.repository.DmLockRepositoryImpl
import com.example.shine.core.data.repository.LocationRepository
import com.example.shine.core.data.repository.LocationRepositoryImpl
import com.example.shine.core.data.repository.NotificationRepository
import com.example.shine.core.data.repository.NotificationRepositoryImpl
import com.example.shine.core.data.repository.PaymentRepository
import com.example.shine.core.data.repository.PaymentRepositoryImpl
import com.example.shine.core.data.repository.PlanixRepository
import com.example.shine.core.data.repository.PlanixRepositoryImpl
import com.example.shine.core.data.repository.RemoteConfigRepository
import com.example.shine.core.data.repository.RemoteConfigRepositoryImpl
import com.example.shine.core.data.repository.ThemeRepository
import com.example.shine.core.data.repository.ThemeRepositoryImpl
import com.example.shine.core.data.repository.UserRepository
import com.example.shine.core.data.repository.UserRepositoryImpl
import com.example.shine.core.data.repository.WorkspaceRepository
import com.example.shine.core.data.repository.WorkspaceRepositoryImpl
import com.example.shine.core.data.security.AndroidBiometricAvailabilityChecker
import com.example.shine.core.data.security.BiometricAvailabilityChecker
import com.example.shine.core.data.session.ChannelSyncSessionPreloadTask
import com.example.shine.core.data.session.DataSessionCleanupTask
import com.example.shine.core.data.session.NotificationSessionPreloadTask
import com.example.shine.core.data.session.UserSessionPreloadTask
import com.example.shine.core.data.socket.ConversationSocketMediator
import com.example.shine.core.data.sync.ChannelSyncScheduler
import com.example.shine.core.data.sync.FcmTokenSyncScheduler
import com.example.shine.core.data.sync.WorkManagerChannelSyncScheduler
import com.example.shine.core.data.sync.WorkManagerFcmTokenSyncScheduler
import com.example.shine.core.data.time.ElapsedTimeProvider
import com.example.shine.core.data.time.SystemElapsedTimeProvider
import com.example.shine.core.session.SessionCleanupTask
import com.example.shine.core.session.SessionPreloadTask
import com.example.shine.core.socket.SocketMediator
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class DataModule {

    @Binds
    abstract fun bindAlarmRepository(impl: AlarmRepositoryImpl): AlarmRepository

    @Binds
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    abstract fun bindChannelRepository(impl: ChannelRepositoryImpl): ChannelRepository

    @Binds
    abstract fun bindChannelSyncScheduler(impl: WorkManagerChannelSyncScheduler): ChannelSyncScheduler

    @Binds
    abstract fun bindFcmTokenSyncScheduler(impl: WorkManagerFcmTokenSyncScheduler): FcmTokenSyncScheduler

    @Binds
    abstract fun bindDirectMessageRepository(impl: DirectMessageRepositoryImpl): DirectMessageRepository

    @Binds
    abstract fun bindDmLockRepository(impl: DmLockRepositoryImpl): DmLockRepository

    @Binds
    abstract fun bindDmLockManager(impl: DefaultDmLockManager): DmLockManager

    @Binds
    abstract fun bindBiometricAvailabilityChecker(impl: AndroidBiometricAvailabilityChecker): BiometricAvailabilityChecker

    @Binds
    abstract fun bindElapsedTimeProvider(impl: SystemElapsedTimeProvider): ElapsedTimeProvider

    @Binds
    abstract fun bindConversationSettingRepository(impl: ConversationSettingRepositoryImpl): ConversationSettingRepository

    @Binds
    abstract fun bindPlanixRepository(impl: PlanixRepositoryImpl): PlanixRepository

    @Binds
    abstract fun bindWorkspaceRepository(impl: WorkspaceRepositoryImpl): WorkspaceRepository

    @Binds
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository

    @Binds
    abstract fun bindThemeRepository(impl: ThemeRepositoryImpl): ThemeRepository

    @Binds
    abstract fun bindPaymentRepository(impl: PaymentRepositoryImpl): PaymentRepository

    @Binds
    internal abstract fun bindPaymentEventHandler(impl: PaymentRepositoryImpl): PaymentEventHandler

    @Binds
    abstract fun bindLocationRepository(impl: LocationRepositoryImpl): LocationRepository

    @Binds
    abstract fun bindNotificationRepository(impl: NotificationRepositoryImpl): NotificationRepository

    @Binds
    abstract fun bindRemoteConfigRepository(impl: RemoteConfigRepositoryImpl): RemoteConfigRepository

    @Binds
    @IntoSet
    abstract fun bindConversationSocketMediator(impl: ConversationSocketMediator): SocketMediator

    @Binds
    @IntoSet
    abstract fun bindUserSessionPreloadTask(impl: UserSessionPreloadTask): SessionPreloadTask

    @Binds
    @IntoSet
    abstract fun bindChannelSyncSessionPreloadTask(impl: ChannelSyncSessionPreloadTask): SessionPreloadTask

    @Binds
    @IntoSet
    abstract fun bindNotificationSessionPreloadTask(impl: NotificationSessionPreloadTask): SessionPreloadTask

    @Binds
    @IntoSet
    abstract fun bindDataSessionCleanupTask(impl: DataSessionCleanupTask): SessionCleanupTask

    @Binds
    @IntoSet
    internal abstract fun bindPaymentLifecycleStartupTask(impl: PaymentLifecycleManager): AppStartupTask

    @Binds
    @IntoSet
    internal abstract fun bindDmLockStartupTask(impl: DefaultDmLockManager): AppStartupTask
}
