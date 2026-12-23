package com.example.shine.feature.recorder

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
@Suppress("unused")
abstract class VoiceRecorderModule {

    @Binds
    @ViewModelScoped
    abstract fun bindVoiceRecordingStore(impl: LocalVoiceRecordingStore): VoiceRecordingStore
}
