package com.example.shine.feature.camera.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation3.runtime.result.LocalResultEventBus
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.entryProviderInstaller
import com.example.shine.feature.camera.CameraRoute
import com.example.shine.feature.camera.CameraViewModel
import com.example.shine.feature.camera.CaptureMediaPreviewRoute
import com.example.shine.feature.camera.api.CameraCaptureNavKey
import com.example.shine.feature.camera.api.CaptureMediaPreviewNavKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
object CameraNavigationModule {

    @Provides
    @IntoSet
    fun provideCameraEntries(): EntryProviderInstaller = entryProviderInstaller { navigator ->
        entry<CameraCaptureNavKey> { key ->
            val viewModel = hiltViewModel<CameraViewModel>()
            CameraRoute(
                viewModel = viewModel,
                allowedModes = key.modes.toSet(),
                onMediaCaptured = { media ->
                    navigator.navigate(
                        CaptureMediaPreviewNavKey(
                            media = media,
                            resultKey = key.resultKey,
                        ),
                    )
                },
                onClose = { navigator.pop() },
            )
        }

        entry<CaptureMediaPreviewNavKey> { key ->
            val resultBus = LocalResultEventBus.current
            CaptureMediaPreviewRoute(
                media = key.media,
                onRetake = { navigator.pop() },
                onConfirm = { confirmedMedia ->
                    if (key.resultKey.isNotBlank()) {
                        resultBus.sendResult(key.resultKey, confirmedMedia.uri)
                    }
                    navigator.removeAll { it is CaptureMediaPreviewNavKey || it is CameraCaptureNavKey }
                },
            )
        }
    }
}
