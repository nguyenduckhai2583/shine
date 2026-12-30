package com.example.shine.feature.camera

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

class CaptureMediaPreviewViewModelTest {

    @Test
    fun photoMedia_whenInitialized_doesNotCreatePlayer() {
        var createdCount = 0
        val viewModel = CaptureMediaPreviewViewModel(
            media = CapturedMedia.Photo(uri = "content://media/photo/1"),
        ) {
            createdCount++
            mock(Player::class.java)
        }

        assertEquals(0, createdCount)
        assertNull(viewModel.player.value)
    }

    @Test
    fun videoMedia_whenInitialized_createsPlayerForVideoUri() {
        val fakePlayer = mock(Player::class.java)
        var capturedUri: String? = null
        val videoUri = "content://media/video/42"

        val viewModel = CaptureMediaPreviewViewModel(
            media = CapturedMedia.Video(uri = videoUri, durationMs = 5_000L),
        ) { uri ->
            capturedUri = uri
            fakePlayer
        }

        assertEquals(videoUri, capturedUri)
        assertSame(fakePlayer, viewModel.player.value)
    }

    @Test
    fun playingVideo_whenHostPausedAndResumed_pausesThenResumesPlayback() {
        val fakePlayer = mock(Player::class.java)
        `when`(fakePlayer.playWhenReady).thenReturn(true)

        val viewModel = CaptureMediaPreviewViewModel(
            media = CapturedMedia.Video(uri = "content://media/video/1", durationMs = 5_000L),
        ) { fakePlayer }

        viewModel.onHostPaused()
        verify(fakePlayer, times(1)).pause()

        viewModel.onHostResumed()
        verify(fakePlayer, times(1)).play()

        // Resuming again without a prior pause while playing should not trigger play() again.
        viewModel.onHostResumed()
        verify(fakePlayer, times(1)).play()
    }

    @Test
    fun pausedVideo_whenHostPausedAndResumed_staysPaused() {
        val fakePlayer = mock(Player::class.java)
        `when`(fakePlayer.playWhenReady).thenReturn(false)

        val viewModel = CaptureMediaPreviewViewModel(
            media = CapturedMedia.Video(uri = "content://media/video/1", durationMs = 5_000L),
        ) { fakePlayer }

        viewModel.onHostPaused()
        verify(fakePlayer, never()).pause()

        viewModel.onHostResumed()
        verify(fakePlayer, never()).play()
    }

    @Test
    fun videoPlayer_whenReleasedMultipleTimes_releasesOnlyOnceAndClearsState() {
        val fakePlayer = mock(Player::class.java)
        `when`(fakePlayer.playWhenReady).thenReturn(true)

        val viewModel = CaptureMediaPreviewViewModel(
            media = CapturedMedia.Video(uri = "content://media/video/1", durationMs = 5_000L),
        ) { fakePlayer }

        viewModel.onHostPaused()
        viewModel.releasePlayer()
        viewModel.releasePlayer()
        viewModel.onHostResumed()

        assertNull(viewModel.player.value)
        verify(fakePlayer, times(1)).release()
        verify(fakePlayer, never()).play()
    }
}
