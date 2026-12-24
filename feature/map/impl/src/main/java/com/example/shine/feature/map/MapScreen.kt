package com.example.shine.feature.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationDisabled
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shine.core.common.permission.AppPermission
import com.example.shine.core.common.permission.PermissionStatus
import com.example.shine.core.common.permission.rememberPermissionState
import com.example.shine.core.common.util.canPostPromotedNotifications
import com.example.shine.core.common.util.openLocationSettings
import com.example.shine.core.common.util.openPromotedNotificationSettings
import com.example.shine.core.designsystem.component.ShineTopAppBar
import com.example.shine.core.designsystem.theme.MultiDevicePreviews
import com.example.shine.core.designsystem.theme.ShineTheme
import com.example.shine.core.model.LocationData
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraMoveStartedReason
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun MapRoute(
    viewModel: MapViewModel,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val locationPermissionState = rememberPermissionState(AppPermission.Location)
    val notificationPermissionState = rememberPermissionState(AppPermission.PostNotifications)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var canPostLiveUpdates by remember { mutableStateOf(context.canPostPromotedNotifications()) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        canPostLiveUpdates = context.canPostPromotedNotifications()
    }

    LaunchedEffect(locationPermissionState.status) {
        val status = locationPermissionState.status
        viewModel.onPermissionStatusChanged(status)

        when (status) {
            PermissionStatus.Idle -> locationPermissionState.request()

            PermissionStatus.Granted -> if (notificationPermissionState.status == PermissionStatus.Idle) {
                notificationPermissionState.request()
            }

            PermissionStatus.Denied,
            PermissionStatus.PermanentDenied,
            -> Unit
        }
    }

    MapScreen(
        uiState = uiState,
        showEnableLiveUpdates = !canPostLiveUpdates,
        onOpenAppSettings = locationPermissionState::openSettings,
        onOpenLocationSettings = { context.openLocationSettings() },
        onOpenLiveUpdateSettings = { context.openPromotedNotificationSettings() },
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun MapScreen(
    uiState: MapUiState,
    onOpenLocationSettings: () -> Unit,
    modifier: Modifier = Modifier,
    showEnableLiveUpdates: Boolean = false,
    onOpenAppSettings: () -> Unit = {},
    onOpenLiveUpdateSettings: () -> Unit = {},
    onBack: (() -> Unit)? = null,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            ShineTopAppBar(
                title = stringResource(R.string.map_title),
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (uiState) {
                MapUiState.Loading -> Unit

                MapUiState.PermissionDenied -> {
                    MapPermissionDeniedWidget(
                        icon = Icons.Filled.LocationDisabled,
                        title = stringResource(R.string.map_permission_title),
                        message = stringResource(R.string.map_permission_settings_message),
                        buttonText = stringResource(R.string.map_open_settings_button),
                        onAction = onOpenAppSettings,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                MapUiState.LocationDisabled -> {
                    MapPermissionDeniedWidget(
                        icon = Icons.Filled.Warning,
                        title = stringResource(R.string.map_location_disabled_title),
                        message = stringResource(R.string.map_location_disabled_message),
                        buttonText = stringResource(R.string.map_turn_on_location_button),
                        onAction = onOpenLocationSettings,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                is MapUiState.Tracking -> {
                    MapBody(
                        userLocation = uiState.userLocation,
                        showEnableLiveUpdates = showEnableLiveUpdates,
                        onOpenLiveUpdateSettings = onOpenLiveUpdateSettings,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun MapBody(
    userLocation: LocationData?,
    showEnableLiveUpdates: Boolean,
    onOpenLiveUpdateSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    var hasUserMovedCamera by remember { mutableStateOf(false) }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            MapConstants.DEFAULT_LAT_LNG,
            MapConstants.DEFAULT_CITY_ZOOM,
        )
    }

    LaunchedEffect(userLocation, hasUserMovedCamera) {
        val location = userLocation ?: return@LaunchedEffect
        if (!hasUserMovedCamera) {
            cameraPositionState.animate(location.toCameraUpdate())
        }
    }

    LaunchedEffect(cameraPositionState.isMoving) {
        if (cameraPositionState.isMoving &&
            cameraPositionState.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE
        ) {
            hasUserMovedCamera = true
        }
    }

    val mapProperties = remember {
        MapProperties(isMyLocationEnabled = true)
    }
    val mapUiSettings = remember {
        MapUiSettings(
            myLocationButtonEnabled = false,
            zoomControlsEnabled = true,
            compassEnabled = true,
        )
    }

    Box(modifier = modifier) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = mapProperties,
            uiSettings = mapUiSettings,
        ) {
            userLocation?.let { location ->
                val markerPosition = LatLng(location.latitude, location.longitude)
                val markerState = rememberUpdatedMarkerState(position = markerPosition)
                Marker(
                    state = markerState,
                    title = stringResource(R.string.map_user_marker_title),
                    snippet = stringResource(
                        R.string.map_coordinates_format,
                        location.latitude,
                        location.longitude,
                    ),
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FloatingActionButton(
                onClick = {
                    hasUserMovedCamera = false
                    userLocation?.let { location ->
                        coroutineScope.launch {
                            cameraPositionState.animate(location.toCameraUpdate())
                        }
                    }
                },
                modifier = Modifier.align(Alignment.End),
            ) {
                Icon(
                    imageVector = if (!hasUserMovedCamera && userLocation != null) {
                        Icons.Filled.MyLocation
                    } else {
                        Icons.Filled.LocationSearching
                    },
                    contentDescription = stringResource(R.string.map_recenter),
                )
            }

            LocationStatusCard(
                userLocation = userLocation,
                showEnableLiveUpdates = showEnableLiveUpdates,
                onOpenLiveUpdateSettings = onOpenLiveUpdateSettings,
            )
        }
    }
}

private fun LocationData.toCameraUpdate() = CameraUpdateFactory.newLatLngZoom(
    LatLng(latitude, longitude),
    MapConstants.USER_LOCATION_ZOOM,
)

@Composable
private fun MapPermissionDeniedWidget(
    icon: ImageVector,
    title: String,
    message: String,
    buttonText: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.errorContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = MaterialTheme.colorScheme.onErrorContainer,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = onAction) {
            Text(text = buttonText)
        }
    }
}

@Composable
private fun LocationStatusCard(
    userLocation: LocationData?,
    showEnableLiveUpdates: Boolean,
    onOpenLiveUpdateSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.GpsFixed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = userLocation?.let { location ->
                        stringResource(
                            R.string.map_coordinates_format,
                            location.latitude,
                            location.longitude,
                        )
                    } ?: "--",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AssistChip(
                    onClick = {},
                    enabled = false,
                    label = {
                        Text(
                            text = stringResource(R.string.map_foreground_active),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                )
                userLocation?.accuracyMeters?.let { accuracy ->
                    AssistChip(
                        onClick = {},
                        enabled = false,
                        label = {
                            Text(
                                text = stringResource(
                                    R.string.map_accuracy_format,
                                    accuracy.roundToInt(),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                    )
                }
                if (showEnableLiveUpdates) {
                    AssistChip(
                        onClick = onOpenLiveUpdateSettings,
                        label = {
                            Text(
                                text = stringResource(R.string.map_enable_live_updates_button),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                    )
                }
            }
        }
    }
}

@MultiDevicePreviews
@Composable
private fun MapScreenPreview() {
    ShineTheme(dynamicColor = false) {
        MapScreen(
            uiState = MapUiState.Tracking(
                userLocation = LocationData(
                    latitude = 10.776889,
                    longitude = 106.700806,
                    accuracyMeters = 12f,
                ),
            ),
            onOpenLocationSettings = {},
            onBack = {},
        )
    }
}

@MultiDevicePreviews
@Composable
private fun MapScreenLocationDisabledPreview() {
    ShineTheme(dynamicColor = false) {
        MapScreen(
            uiState = MapUiState.LocationDisabled,
            onOpenLocationSettings = {},
            onBack = {},
        )
    }
}
