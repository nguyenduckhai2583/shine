package com.example.shine.feature.profile

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.ResultEffect
import coil.compose.AsyncImage
import com.example.shine.core.designsystem.component.MediaPickerBottomSheet
import com.example.shine.core.designsystem.component.MediaPickerType
import com.example.shine.core.designsystem.component.ShineTopAppBar
import com.example.shine.core.designsystem.theme.MultiDevicePreviews
import com.example.shine.core.designsystem.theme.ShineTheme
import com.example.shine.core.navigation.sharedElement
import com.example.shine.feature.profile.api.PROFILE_AVATAR_RESULT_KEY
import kotlin.math.sqrt

@Composable
fun ProfileRoute(
    viewModel: ProfileViewModel,
    onOpenCamera: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ResultEffect<String>(resultKey = PROFILE_AVATAR_RESULT_KEY) { uriString ->
        viewModel.onAvatarSelected(uriString.toUri())
    }

    ProfileScreen(
        uiState = uiState,
        onBack = onBack,
        onAvatarSelected = viewModel::onAvatarSelected,
        onOpenCamera = onOpenCamera,
        onDismissError = viewModel::clearErrorMessage,
        modifier = modifier,
    )
}

@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    onAvatarSelected: (Uri) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onOpenCamera: () -> Unit = {},
    onDismissError: () -> Unit = {},
) {
    var showImagePicker by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val isUploading = uiState.uploadState is UploadState.Uploading
    val selectedAvatarUri = (uiState.uploadState as? UploadState.Uploading)?.selectedUri

    val context = LocalContext.current
    val uploadError = uiState.uploadState as? UploadState.Error
    uploadError?.let { error ->
        LaunchedEffect(error) {
            snackbarHostState.showSnackbar(error.message.asString(context))
            onDismissError()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ShineTopAppBar(
                title = "My Profile",
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(48.dp))

            val avatarRadius = 64.dp
            val edgeOffset = avatarRadius * sqrt(0.5f)

            // Avatar container with camera action badge
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(avatarRadius * 2 + 32.dp),
            ) {
                // Avatar image / initials
                Box(
                    modifier = Modifier
                        .sharedElement(key = "user_avatar")
                        .size(avatarRadius * 2)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable(enabled = !isUploading) { showImagePicker = true },
                    contentAlignment = Alignment.Center,
                ) {
                    val avatarSource = selectedAvatarUri ?: uiState.avatarUrl
                    if (avatarSource != null) {
                        AsyncImage(
                            model = avatarSource,
                            contentDescription = "Profile Avatar",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        val initial = uiState.name.take(1).uppercase().ifEmpty { "U" }
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }

                    if (isUploading) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(36.dp),
                                color = Color.White,
                                strokeWidth = 3.dp,
                            )
                        }
                    }
                }

                // Camera action badge overlay
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(x = edgeOffset, y = edgeOffset)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (isUploading) {
                                MaterialTheme.colorScheme.outline
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                        .border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.surface,
                            shape = CircleShape,
                        )
                        .clickable(enabled = !isUploading) { showImagePicker = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = "Update avatar",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Button for updating avatar
            FilledTonalButton(
                onClick = { showImagePicker = true },
                enabled = !isUploading,
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(text = if (isUploading) "Uploading..." else "Change Avatar")
            }

            Spacer(modifier = Modifier.height(32.dp))

            // User name display
            Text(
                text = uiState.name.ifEmpty { "User" },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    MediaPickerBottomSheet(
        visible = showImagePicker,
        onDismissRequest = { showImagePicker = false },
        onMediaPicked = onAvatarSelected,
        onOpenCamera = onOpenCamera,
        mediaType = MediaPickerType.IMAGE_ONLY,
        title = "Profile Photo",
    )
}

@MultiDevicePreviews
@Composable
private fun ProfileScreenPreview() {
    ShineTheme(dynamicColor = false) {
        ProfileScreen(
            uiState = ProfileUiState(
                name = "Jane Doe",
                avatarUrl = null,
                uploadState = UploadState.Idle,
            ),
            onBack = {},
            onAvatarSelected = {},
        )
    }
}
