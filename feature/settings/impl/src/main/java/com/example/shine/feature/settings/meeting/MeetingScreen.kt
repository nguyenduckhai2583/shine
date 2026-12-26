package com.example.shine.feature.settings.meeting

import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import coil.compose.AsyncImage
import com.example.shine.feature.settings.R

private const val MEETING_PARTICIPANT_AVATAR_URL =
    "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRsIv-4qdwBo6I8reav1vi405p4UPIvxoMLoAakqBfSMMlB7v3lTP-eTGc&s=10"

@Composable
fun MeetingRoute(
    onBack: (() -> Unit)?,
    onCloseToHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalActivity.current as? ComponentActivity
    val currentOnCloseToHome by rememberUpdatedState(onCloseToHome)
    var isInPipMode by remember(activity) {
        mutableStateOf(activity?.isInPictureInPictureMode == true)
    }

    val pipTitle = stringResource(R.string.meeting_title)
    val pipSubtitle = stringResource(R.string.meeting_subtitle)

    DisposableEffect(activity) {
        if (activity == null) return@DisposableEffect onDispose {}
        val listener = Consumer<PictureInPictureModeChangedInfo> { info ->
            isInPipMode = info.isInPictureInPictureMode
            if ((!info.isInPictureInPictureMode) &&
                (activity.lifecycle.currentState == Lifecycle.State.CREATED)
            ) {
                currentOnCloseToHome()
            }
        }
        activity.addOnPictureInPictureModeChangedListener(listener)
        onDispose {
            activity.removeOnPictureInPictureModeChangedListener(listener)
        }
    }

    val isPipSupported = remember(activity) {
        activity?.packageManager?.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE) == true
    }

    MeetingScreen(
        title = pipTitle,
        subtitle = pipSubtitle,
        isInPipMode = isInPipMode,
        isPipSupported = isPipSupported,
        onBack = onBack,
        onEnterPipClick = {
            if (activity != null && isPipSupported) {
                val params = buildPipParams(
                    title = pipTitle,
                    subtitle = pipSubtitle,
                )
                try {
                    activity.enterPictureInPictureMode(params)
                } catch (_: IllegalStateException) {
                    // PiP may be disabled for this app in system settings or blocked by activity state.
                }
            }
        },
        modifier = modifier,
    )
}

@Composable
fun MeetingScreen(
    title: String,
    subtitle: String,
    isInPipMode: Boolean,
    isPipSupported: Boolean,
    onBack: (() -> Unit)?,
    onEnterPipClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isInPipMode) {
        ParticipantPhotoAvatar(modifier = modifier.fillMaxSize())
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    onBack?.let { backAction ->
                        IconButton(onClick = backAction) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.meeting_cd_back),
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (isPipSupported) {
                FloatingActionButton(onClick = onEnterPipClick) {
                    Icon(
                        imageVector = Icons.Filled.PictureInPictureAlt,
                        contentDescription = stringResource(R.string.meeting_cd_enter_pip),
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "U",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }

            ParticipantPhotoAvatar(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}

@Composable
private fun ParticipantPhotoAvatar(
    modifier: Modifier = Modifier,
) {
    AsyncImage(
        model = MEETING_PARTICIPANT_AVATAR_URL,
        contentDescription = stringResource(R.string.meeting_cd_participant_avatar),
        modifier = modifier.background(MaterialTheme.colorScheme.secondaryContainer),
        contentScale = ContentScale.Crop,
    )
}

private fun buildPipParams(
    title: String,
    subtitle: String,
): PictureInPictureParams {
    val builder = PictureInPictureParams.Builder()
        .setAspectRatio(Rational(4, 3))
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        builder.setSeamlessResizeEnabled(false)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        builder
            .setTitle(title)
            .setSubtitle(subtitle)
    }
    return builder.build()
}
