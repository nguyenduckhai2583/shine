package com.example.shine.feature.channel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.shine.core.model.Channel
import kotlinx.coroutines.launch

@Composable
internal fun ChannelSearchBar(
    uiState: ChannelSearchUiState,
    onQueryChange: (String) -> Unit,
    onChannelClick: (Channel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val searchBarState = rememberSearchBarState()
    val textFieldState = rememberTextFieldState(initialText = uiState.query)
    val scope = rememberCoroutineScope()
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }
            .collect { currentOnQueryChange(it) }
    }

    LaunchedEffect(searchBarState.currentValue) {
        if ((searchBarState.currentValue == SearchBarValue.Collapsed) && textFieldState.text.isNotEmpty()) {
            textFieldState.clearText()
        }
    }

    LaunchedEffect(uiState.workspaceId) {
        if (textFieldState.text.isNotEmpty()) {
            textFieldState.clearText()
        }
    }

    val collapseSearch: () -> Unit = {
        textFieldState.clearText()
        scope.launch { searchBarState.animateToCollapsed() }
    }

    val inputField: @Composable () -> Unit = {
        val isExpanded = searchBarState.currentValue == SearchBarValue.Expanded
        SearchBarDefaults.InputField(
            searchBarState = searchBarState,
            textFieldState = textFieldState,
            onSearch = { },
            placeholder = { Text(stringResource(R.string.channel_search_placeholder)) },
            leadingIcon = {
                if (isExpanded) {
                    IconButton(onClick = collapseSearch) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.channel_search_back),
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                    )
                }
            },
            trailingIcon = if (textFieldState.text.isNotEmpty()) {
                {
                    IconButton(onClick = { textFieldState.clearText() }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.channel_search_clear),
                        )
                    }
                }
            } else {
                null
            },
        )
    }

    SearchBar(
        state = searchBarState,
        inputField = inputField,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp),
    )

    ExpandedFullScreenSearchBar(
        state = searchBarState,
        inputField = inputField,
    ) {
        ChannelSearchResults(
            query = uiState.query,
            recentChannels = uiState.recentChannels,
            searchResults = uiState.searchResults,
            onChannelClick = { channel ->
                collapseSearch()
                onChannelClick(channel)
            },
        )
    }
}

@Composable
private fun ChannelSearchResults(
    query: String,
    recentChannels: List<Channel>,
    searchResults: List<Channel>,
    onChannelClick: (Channel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trimmedQuery = query.trim()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        if (trimmedQuery.isEmpty()) {
            item(key = "recent_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.channel_search_recent_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (recentChannels.isEmpty()) {
                item(key = "recent_empty") {
                    Text(
                        text = stringResource(R.string.channel_search_recent_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            } else {
                items(
                    items = recentChannels,
                    key = { "recent_${it.id}" },
                    contentType = { "recent_channel_item" },
                ) { channel ->
                    ChannelItem(
                        channel = channel,
                        isSelected = false,
                        sharedScopes = null,
                        onClick = { onChannelClick(channel) },
                    )
                }
            }
        } else if (searchResults.isEmpty()) {
            item(key = "search_empty") {
                Text(
                    text = stringResource(R.string.channel_search_no_results, trimmedQuery),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                )
            }
        } else {
            items(
                items = searchResults,
                key = { "search_${it.id}" },
                contentType = { "search_channel_item" },
            ) { channel ->
                ChannelItem(
                    channel = channel,
                    isSelected = false,
                    sharedScopes = null,
                    onClick = { onChannelClick(channel) },
                )
            }
        }
    }
}
