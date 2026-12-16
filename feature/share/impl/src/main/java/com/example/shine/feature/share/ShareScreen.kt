package com.example.shine.feature.share

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.shine.core.common.util.TimeFormatter
import com.example.shine.core.designsystem.component.SearchTextField
import com.example.shine.core.designsystem.component.ShineTopAppBar
import com.example.shine.core.designsystem.theme.ShineTheme
import com.example.shine.core.model.Channel
import com.example.shine.core.model.ConversationType
import com.example.shine.core.model.DirectMessage

@Composable
fun ShareRoute(
    viewModel: ShareViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ShareScreen(
        uiState = uiState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onTargetClick = viewModel::onTargetClick,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun ShareScreen(
    uiState: ShareUiState,
    onSearchQueryChange: (String) -> Unit,
    onTargetClick: (ShareTarget) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSearching = uiState.searchQuery.isNotBlank()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            ShineTopAppBar(
                title = stringResource(R.string.share_title),
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            SharedMediaPreviewRow(imageUris = uiState.imageUris)

            SearchTextField(
                onQueryChange = onSearchQueryChange,
                placeholder = stringResource(R.string.share_search_placeholder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )

            Text(
                text = if (isSearching) {
                    stringResource(R.string.share_section_search_results, uiState.targets.size)
                } else {
                    stringResource(R.string.share_section_recent)
                },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                uiState.targets.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isSearching) {
                                stringResource(
                                    R.string.share_empty_search_results,
                                    uiState.searchQuery.trim(),
                                )
                            } else {
                                stringResource(R.string.share_empty_conversations)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        items(
                            items = uiState.targets,
                            key = { target ->
                                when (target) {
                                    is ShareTarget.ChannelTarget -> "channel_${target.id}"
                                    is ShareTarget.DmTarget -> "dm_${target.id}"
                                }
                            },
                            contentType = { target ->
                                when (target) {
                                    is ShareTarget.ChannelTarget -> "channel"
                                    is ShareTarget.DmTarget -> "dm"
                                }
                            },
                        ) { target ->
                            ShareTargetRow(
                                target = target,
                                onClick = { onTargetClick(target) },
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedMediaPreviewRow(
    imageUris: List<String>,
    modifier: Modifier = Modifier,
) {
    if (imageUris.isEmpty()) return

    val contentDescription = stringResource(R.string.share_image_preview_description)

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(
            items = imageUris,
            key = { index, uri -> "${index}_$uri" },
            contentType = { _, _ -> "preview_image" },
        ) { _, uri ->
            PreviewImageItem(
                uri = uri,
                contentDescription = contentDescription,
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
        }
    }
}

@Composable
private fun PreviewImageItem(
    uri: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val errorPainter = rememberVectorPainter(Icons.Default.BrokenImage)
    AsyncImage(
        model = uri,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        error = errorPainter,
        modifier = modifier,
    )
}

@Composable
private fun ShareTargetRow(
    target: ShareTarget,
    onClick: () -> Unit,
) {
    val timeLabel = remember(target.recencySeconds) {
        TimeFormatter.formatTimeAgo(target.recencySeconds)
    }
    val icon = when (target) {
        is ShareTarget.ChannelTarget -> if (target.channel.isPrivate) Icons.Default.Lock else Icons.Default.Tag
        is ShareTarget.DmTarget -> Icons.Default.AccountCircle
    }
    val iconTint = when (target) {
        is ShareTarget.ChannelTarget -> MaterialTheme.colorScheme.primary
        is ShareTarget.DmTarget -> MaterialTheme.colorScheme.secondary
    }
    val subtitle = when (target) {
        is ShareTarget.ChannelTarget -> target.channel.categoryName ?: stringResource(R.string.share_channel_label)
        is ShareTarget.DmTarget -> stringResource(R.string.share_dm_label)
    }

    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
            )
        },
        headlineContent = {
            Text(
                text = target.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(
                text = subtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = if (timeLabel.isNotEmpty()) {
            {
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            null
        },
    )
}

private val previewTargets = listOf(
    ShareTarget.ChannelTarget(
        channel = Channel(
            id = "c1",
            name = "general",
            isPrivate = false,
            isEncrypted = false,
            isDefault = true,
            categoryName = "Company",
            createdAt = 1_779_700_000L,
            lastActivityAt = 1_790_753_979L,
        ),
    ),
    ShareTarget.DmTarget(
        directMessage = DirectMessage(
            id = "d1",
            name = "Alice Smith",
            type = ConversationType.DIRECT,
            lastActivityAt = 1_790_750_000L,
        ),
    ),
    ShareTarget.ChannelTarget(
        channel = Channel(
            id = "c2",
            name = "devops-support",
            isPrivate = true,
            isEncrypted = false,
            isDefault = false,
            categoryName = null,
            createdAt = 1_779_600_000L,
            lastActivityAt = 1_790_700_000L,
        ),
    ),
)

@Preview(showBackground = true)
@Composable
private fun ShareSinglePreview() {
    ShineTheme(dynamicColor = false) {
        ShareScreen(
            uiState = ShareUiState(
                imageUris = listOf("content://media/external/images/1"),
                targets = previewTargets,
                isLoading = false,
            ),
            onSearchQueryChange = {},
            onTargetClick = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ShareMultiplePreview() {
    ShineTheme(dynamicColor = false) {
        ShareScreen(
            uiState = ShareUiState(
                imageUris = listOf(
                    "content://media/external/images/1",
                    "content://media/external/images/2",
                    "content://media/external/images/3",
                ),
                targets = previewTargets,
                isLoading = false,
            ),
            onSearchQueryChange = {},
            onTargetClick = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ShareEmptySearchPreview() {
    ShineTheme(dynamicColor = false) {
        ShareScreen(
            uiState = ShareUiState(
                imageUris = listOf("content://media/external/images/1"),
                searchQuery = "nonexistent",
                targets = emptyList(),
                isLoading = false,
            ),
            onSearchQueryChange = {},
            onTargetClick = {},
            onBack = {},
        )
    }
}
