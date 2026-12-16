package com.example.shine.feature.channel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shine.core.designsystem.theme.ShineTheme
import com.example.shine.core.model.Channel
import com.example.shine.core.model.SyncStatus
import com.example.shine.core.navigation.SharedTransitionScopes
import com.example.shine.core.navigation.rememberSharedTransitionScopes

@Composable
fun ChannelsRoute(
    onChannelClick: (Channel) -> Unit,
    modifier: Modifier = Modifier,
    selectedChannelId: String? = null,
    viewModel: ChannelViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }

    uiState.userError?.let { error ->
        LaunchedEffect(error) {
            snackbarHostState.showSnackbar(error.asString(context))
            viewModel.clearError()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Create channel",
                )
            }
        },
    ) { innerPadding ->
        ChannelsContent(
            uiState = uiState,
            selectedChannelId = selectedChannelId,
            onChannelClick = onChannelClick,
            onRefresh = viewModel::refresh,
            onDeleteChannel = viewModel::deleteFailedChannel,
            modifier = Modifier.padding(innerPadding),
        )

        if (showCreateDialog) {
            CreateChannelDialog(
                onDismiss = { showCreateDialog = false },
                onCreateChannel = { name ->
                    viewModel.createChannel(name)
                    showCreateDialog = false
                },
            )
        }
    }
}

@Composable
fun ChannelsContent(
    uiState: ChannelUiState,
    onChannelClick: (Channel) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    selectedChannelId: String? = null,
    onDeleteChannel: (String) -> Unit = {},
) {
    var errorChannelToHandle by remember { mutableStateOf<Channel?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
    ) {
        when {
            uiState.isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            uiState.channels.isEmpty() -> {
                PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.padding(24.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tag,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "No channels yet",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Channels are where conversations happen. Tap + to create a public channel.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            else -> {
                val sharedScopes = rememberSharedTransitionScopes()
                PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("channels_list"),
                        contentPadding = PaddingValues(bottom = 88.dp),
                    ) {
                        items(
                            items = uiState.channels,
                            key = { it.id },
                            contentType = { "channel_item" },
                        ) { channel ->
                            val isSelected = channel.id == selectedChannelId
                            ChannelItem(
                                channel = channel,
                                isSelected = isSelected,
                                sharedScopes = sharedScopes,
                                onClick = {
                                    when (channel.syncStatus) {
                                        SyncStatus.SYNCED -> onChannelClick(channel)
                                        SyncStatus.ERROR -> errorChannelToHandle = channel
                                        SyncStatus.PENDING -> { /* Disabled */ }
                                    }
                                },
                                modifier = Modifier
                                    .animateItem()
                                    .testTag("channel_item"),
                            )
                            HorizontalDivider(modifier = Modifier.animateItem())
                        }
                    }
                }
            }
        }

        errorChannelToHandle?.let { channel ->
            AlertDialog(
                onDismissRequest = { errorChannelToHandle = null },
                title = { Text(stringResource(R.string.channel_error_dialog_title)) },
                text = {
                    Text(
                        channel.syncErrorMessage
                            ?: stringResource(
                                R.string.channel_error_dialog_default_message,
                                channel.name,
                            )
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteChannel(channel.id)
                            errorChannelToHandle = null
                        }
                    ) {
                        Text(stringResource(R.string.action_delete))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { errorChannelToHandle = null }
                    ) {
                        Text(stringResource(android.R.string.cancel))
                    }
                }
            )
        }
    }
}

@Composable
private fun ChannelItem(
    channel: Channel,
    isSelected: Boolean,
    sharedScopes: SharedTransitionScopes?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPending = channel.syncStatus == SyncStatus.PENDING
    val isError = channel.syncStatus == SyncStatus.ERROR
    val isEnabled = channel.syncStatus == SyncStatus.SYNCED || isError

    val sharedBoundsModifier = if (sharedScopes != null) {
        with(sharedScopes.sharedScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = "channel_${channel.id}"),
                animatedVisibilityScope = sharedScopes.animatedScope,
            )
        }
    } else {
        Modifier
    }

    Surface(
        selected = isSelected,
        onClick = onClick,
        enabled = isEnabled,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            Color.Transparent
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .then(sharedBoundsModifier),
    ) {
        ListItem(
            colors = ListItemDefaults.colors(
                containerColor = Color.Transparent,
                headlineColor = if (isSelected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else if (isPending) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                leadingIconColor = if (isSelected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else if (isPending) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            ),
            leadingContent = {
                Icon(
                    imageVector = if (channel.isPrivate) Icons.Filled.Lock else Icons.Filled.Tag,
                    contentDescription = if (channel.isPrivate) "Private channel" else "Public channel",
                )
            },
            headlineContent = {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                )
            },
            supportingContent = channel.categoryName?.let {
                {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            },
            trailingContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    AnimatedVisibility(
                        visible = isPending,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Sync,
                            contentDescription = "Syncing",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    AnimatedVisibility(
                        visible = isError,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = "Sync failed",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ChannelsContentPreview() {
    ShineTheme(dynamicColor = false) {
        ChannelsContent(
            uiState = ChannelUiState(
                channels = listOf(
                    Channel("1", "general",
                        isPrivate = false,
                        isEncrypted = false,
                        isDefault = true,
                        categoryName = null,
                        createdAt = null,
                        lastActivityAt = null
                    ),
                    Channel("2", "pending-channel",
                        isPrivate = false,
                        isEncrypted = false,
                        isDefault = false,
                        categoryName = null,
                        createdAt = null,
                        lastActivityAt = null,
                        syncStatus = SyncStatus.PENDING
                    ),
                    Channel("3", "error-channel",
                        isPrivate = false,
                        isEncrypted = false,
                        isDefault = false,
                        categoryName = null,
                        createdAt = null,
                        lastActivityAt = null,
                        syncStatus = SyncStatus.ERROR,
                        syncErrorMessage = "Tên kênh đã tồn tại"
                    ),
                ),
            ),
            onChannelClick = {},
            onRefresh = {},
        )
    }
}
