package com.example.shine.core.audio

import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import javax.inject.Inject

interface AudioPlayer {
    val player: Player?
    val state: StateFlow<PlaybackState>
    fun togglePlay(filePath: String)
    fun pause()
    fun stop()
    fun release()
}

/**
 * Single ExoPlayer instance per ViewModel: switching to another recording automatically stops
 * the previous item via setMediaItem(...) without leaking extra player instances.
 */
class Media3AudioPlayer @Inject constructor(
    @ApplicationContext private val context: Context,
) : AudioPlayer {

    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var exoPlayer: ExoPlayer? = null
    override val player: Player?
        get() = exoPlayer

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncPlayingState()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                _state.update { it.copy(isPlaying = false) }
            } else {
                syncPlayingState()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            exoPlayer?.clearMediaItems()
            _state.value = PlaybackState()
        }
    }

    override fun togglePlay(filePath: String) {
        val activePlayer = getOrCreatePlayer()
        val currentPath = _state.value.playingFilePath

        if (currentPath == filePath) {
            if (activePlayer.isPlaying) {
                activePlayer.pause()
            } else {
                if (activePlayer.playbackState == Player.STATE_IDLE) {
                    activePlayer.prepare()
                } else if (activePlayer.playbackState == Player.STATE_ENDED) {
                    activePlayer.seekTo(0L)
                }
                activePlayer.play()
            }
            syncPlayingState()
            return
        }

        activePlayer.stop()
        activePlayer.setMediaItem(MediaItem.fromUri(Uri.fromFile(File(filePath))))
        activePlayer.prepare()
        activePlayer.play()
        _state.value = PlaybackState(
            playingFilePath = filePath,
            isPlaying = true,
        )
    }

    override fun pause() {
        exoPlayer?.pause()
        syncPlayingState()
    }

    override fun stop() {
        exoPlayer?.stop()
        exoPlayer?.clearMediaItems()
        _state.value = PlaybackState()
    }

    override fun release() {
        exoPlayer?.removeListener(listener)
        exoPlayer?.release()
        exoPlayer = null
        _state.value = PlaybackState()
    }

    private fun getOrCreatePlayer(): ExoPlayer =
        exoPlayer ?: ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
            .also { created ->
                created.addListener(listener)
                exoPlayer = created
            }

    private fun syncPlayingState() {
        val activePlayer = exoPlayer ?: return
        val currentPath = _state.value.playingFilePath ?: return
        val isActivelyPlaying = activePlayer.playWhenReady &&
            activePlayer.playbackState != Player.STATE_ENDED &&
            activePlayer.playbackState != Player.STATE_IDLE
        _state.update {
            it.copy(
                playingFilePath = currentPath,
                isPlaying = isActivelyPlaying,
            )
        }
    }
}
