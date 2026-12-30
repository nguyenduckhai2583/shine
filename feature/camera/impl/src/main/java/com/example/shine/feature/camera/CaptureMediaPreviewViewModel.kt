package com.example.shine.feature.camera

import android.content.Context
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate

@HiltViewModel(assistedFactory = CaptureMediaPreviewViewModel.Factory::class)
class CaptureMediaPreviewViewModel internal constructor(
    val media: CapturedMedia,
    createPlayer: (uri: String) -> Player,
) : ViewModel() {

    @Suppress("unused")
    @AssistedInject
    constructor(
        @Assisted media: CapturedMedia,
        @ApplicationContext context: Context,
    ) : this(
        media = media,
        createPlayer = { uri ->
            ExoPlayer.Builder(context).build().apply {
                repeatMode = Player.REPEAT_MODE_ONE
                setMediaItem(MediaItem.fromUri(uri.toUri()))
                prepare()
                playWhenReady = true
            }
        },
    )

    private val _player = MutableStateFlow(
        (media as? CapturedMedia.Video)?.let { (uri) -> createPlayer(uri) },
    )
    val player: StateFlow<Player?> = _player.asStateFlow()

    private var resumeOnForeground = false

    fun onHostPaused() {
        val currentPlayer = _player.value ?: return
        if (currentPlayer.playWhenReady) {
            resumeOnForeground = true
            currentPlayer.pause()
        }
    }

    fun onHostResumed() {
        if (resumeOnForeground) {
            _player.value?.play()
            resumeOnForeground = false
        }
    }

    fun releasePlayer() {
        resumeOnForeground = false
        _player.getAndUpdate { null }?.release()
    }

    override fun onCleared() {
        releasePlayer()
    }

    @AssistedFactory
    interface Factory {
        fun create(media: CapturedMedia): CaptureMediaPreviewViewModel
    }
}
