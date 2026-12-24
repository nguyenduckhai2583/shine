package com.example.shine.feature.dm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shine.core.common.util.TimeFormatter
import com.example.shine.core.designsystem.component.ShineTopAppBar
import com.example.shine.core.designsystem.theme.ShineTheme
import com.example.shine.core.model.ConversationType
import com.example.shine.core.model.DirectMessage
import com.example.shine.feature.dm.bubble.DmBubbleHelper

@Composable
fun DirectMessageDetailRoute(
    viewModel: DirectMessageDetailViewModel,
    modifier: Modifier = Modifier,
    isInBubble: Boolean = false,
    onBack: (() -> Unit)? = null,
    onNavigateToSettings: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var canShowBubble by remember(context, isInBubble) {
        mutableStateOf(!isInBubble && DmBubbleHelper.canShowBubble(context))
    }

    if (!isInBubble) {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            canShowBubble = DmBubbleHelper.canShowBubble(context)
        }

        LaunchedEffect(viewModel) {
            viewModel.bubbleEvents.collect { (directMessage, shortcut, deepLinkHost, messageId) ->
                DmBubbleHelper.showBubble(
                    context = context,
                    directMessage = directMessage,
                    shortcut = shortcut,
                    deepLinkHost = deepLinkHost,
                    messageId = messageId,
                )
            }
        }
    }

    DirectMessageDetailScreen(
        uiState = uiState,
        isInBubble = isInBubble,
        onBack = onBack,
        onPopOutBubble = if (canShowBubble) viewModel::popOutAsBubble else null,
        modifier = modifier,
        onNavigateToSettings = onNavigateToSettings,
    )
}

@Composable
fun DirectMessageDetailScreen(
    uiState: DirectMessageDetailUiState,
    modifier: Modifier = Modifier,
    isInBubble: Boolean = false,
    onBack: (() -> Unit)? = null,
    onPopOutBubble: (() -> Unit)? = null,
    onNavigateToSettings: () -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            ShineTopAppBar(
                title = when (uiState) {
                    is DirectMessageDetailUiState.Success -> uiState.directMessage.name
                    else -> "Direct message info"
                },
                onBack = onBack,
                actions = {
                    if (!isInBubble) {
                        if ((uiState is DirectMessageDetailUiState.Success) && (onPopOutBubble != null)) {
                            IconButton(onClick = onPopOutBubble) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_dm_bubble),
                                    contentDescription = stringResource(R.string.dm_bubble_pop_out_cd),
                                )
                            }
                        }
                        IconButton(onClick = onNavigateToSettings) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Conversation Settings",
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            when (uiState) {
                DirectMessageDetailUiState.Loading -> CircularProgressIndicator()

                is DirectMessageDetailUiState.Success -> DirectMessageInfo(uiState.directMessage)

                is DirectMessageDetailUiState.Error -> Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        uiState.message.asString(),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun DirectMessageInfo(directMessage: DirectMessage) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .testTag("dm_detail_content"),
    ) {
        InfoRow("Name", directMessage.name)
        InfoRow("Type", directMessage.type.name.lowercase().replaceFirstChar { c -> c.uppercase() })
        directMessage.lastActivityAt?.let { InfoRow("Last activity", TimeFormatter.formatDateTime(it)) }
        directMessage.createdAt?.let { InfoRow("Created", TimeFormatter.formatDateTime(it)) }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    ListItem(
        overlineContent = { Text(label) },
        content = { Text(value) },
    )
    HorizontalDivider()
}

@Preview(showBackground = true)
@Composable
private fun DirectMessageDetailScreenPreview() {
    ShineTheme(dynamicColor = false) {
        DirectMessageDetailScreen(
            uiState = DirectMessageDetailUiState.Success(
                directMessage = DirectMessage(
                    id = "1",
                    name = "Alice Smith",
                    type = ConversationType.DIRECT,
                    createdAt = 1_779_700_000L,
                    lastActivityAt = 1_779_780_643L,
                ),
            ),
            onBack = {},
        )
    }
}
