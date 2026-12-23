package com.example.shine.core.audio.di

import com.example.shine.core.audio.AndroidAudioRecorder
import com.example.shine.core.audio.AudioPlayer
import com.example.shine.core.audio.AudioRecorder
import com.example.shine.core.audio.AudioWaveformExtractor
import com.example.shine.core.audio.Media3AudioPlayer
import com.example.shine.core.audio.MediaCodecWaveformExtractor
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
@Suppress("unused")
abstract class AudioModule {

    @Binds
    @ViewModelScoped
    abstract fun bindAudioRecorder(impl: AndroidAudioRecorder): AudioRecorder

    @Binds
    @ViewModelScoped
    abstract fun bindAudioPlayer(impl: Media3AudioPlayer): AudioPlayer

    @Binds
    @ViewModelScoped
    abstract fun bindWaveformExtractor(impl: MediaCodecWaveformExtractor): AudioWaveformExtractor
}
