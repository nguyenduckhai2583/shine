package com.example.shine.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shine.core.common.permission.AppPermission
import com.example.shine.core.common.permission.PermissionStatus
import com.example.shine.core.common.permission.rememberPermissionState
import com.example.shine.core.designsystem.theme.MultiDevicePreviews
import com.example.shine.core.designsystem.theme.ShineTheme
import com.example.shine.core.model.Workspace
import com.example.shine.feature.home.components.HomeDrawerContent
import kotlinx.coroutines.launch

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    channelsContent: @Composable () -> Unit,
    dmsContent: @Composable () -> Unit,
    settingsContent: @Composable () -> Unit,
    onTabSelected: (HomeTab) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.Channels) }
    val notificationPermissionState = rememberPermissionState(AppPermission.PostNotifications)

    LaunchedEffect(notificationPermissionState.status) {
        if (notificationPermissionState.status == PermissionStatus.Idle) {
            notificationPermissionState.request()
        }
    }

    HomeScreen(
        uiState = uiState,
        selectedTab = selectedTab,
        onSelectTab = { tab ->
            if (selectedTab != tab) {
                selectedTab = tab
                onTabSelected(tab)
            }
        },
        onSignOut = viewModel::signOut,
        onSelectWorkspace = viewModel::selectWorkspace,
        channelsContent = channelsContent,
        dmsContent = dmsContent,
        settingsContent = settingsContent,
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    selectedTab: HomeTab,
    onSelectTab: (HomeTab) -> Unit,
    onSignOut: () -> Unit,
    onSelectWorkspace: (String) -> Unit,
    channelsContent: @Composable () -> Unit,
    dmsContent: @Composable () -> Unit,
    settingsContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    drawerState: DrawerState = rememberDrawerState(DrawerValue.Closed),
) {
    val coroutineScope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !uiState.isSwitchingWorkspace,
        modifier = modifier,
        drawerContent = {
            HomeDrawerContent(
                uiState = uiState,
                drawerState = drawerState,
                onSelectWorkspace = { workspaceId ->
                    coroutineScope.launch { drawerState.close() }
                    onSelectWorkspace(workspaceId)
                },
                onSignOut = {
                    coroutineScope.launch { drawerState.close() }
                    onSignOut()
                },
            )
        },
    ) {
        NavigationSuiteScaffold(
            navigationSuiteItems = {
                item(
                    selected = selectedTab == HomeTab.Channels,
                    onClick = { onSelectTab(HomeTab.Channels) },
                    icon = { Icon(Icons.Filled.Tag, contentDescription = stringResource(R.string.home_tab_channels)) },
                    label = { Text(stringResource(R.string.home_tab_channels)) },
                    modifier = Modifier.testTag("home_tab_channels"),
                )
                item(
                    selected = selectedTab == HomeTab.Dms,
                    onClick = { onSelectTab(HomeTab.Dms) },
                    icon = { Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = stringResource(R.string.home_tab_dms)) },
                    label = { Text(stringResource(R.string.home_tab_dms)) },
                    modifier = Modifier.testTag("home_tab_dms"),
                )
                item(
                    selected = selectedTab == HomeTab.Settings,
                    onClick = { onSelectTab(HomeTab.Settings) },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.home_tab_settings)) },
                    label = { Text(stringResource(R.string.home_tab_settings)) },
                    modifier = Modifier.testTag("home_tab_settings"),
                )
            },
        ) {
            Scaffold(
                topBar = {
                    HomeTopAppBar(
                        selectedTab = selectedTab,
                        uiState = uiState,
                        isDrawerEnabled = !uiState.isSwitchingWorkspace,
                    ) {
                        coroutineScope.launch { drawerState.open() }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
                ) {
                    if (uiState.isSwitchingWorkspace) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        key(uiState.selectedWorkspaceId) {
                            when (selectedTab) {
                                HomeTab.Channels -> channelsContent()
                                HomeTab.Dms -> dmsContent()
                                HomeTab.Settings -> settingsContent()
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopAppBar(
    selectedTab: HomeTab,
    uiState: HomeUiState,
    isDrawerEnabled: Boolean,
    onOpenDrawer: () -> Unit,
) {
    TopAppBar(
        navigationIcon = {
            IconButton(
                onClick = onOpenDrawer,
                enabled = isDrawerEnabled,
            ) {
                Icon(Icons.Filled.Menu, contentDescription = stringResource(R.string.home_cd_open_drawer))
            }
        },
        title = {
            Column {
                when (selectedTab) {
                    HomeTab.Channels -> {
                        Text(stringResource(R.string.home_tab_channels))
                        val subtitle = uiState.currentWorkspaceName.ifEmpty { uiState.displayName }
                        if (subtitle.isNotEmpty()) {
                            Text(subtitle, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    HomeTab.Dms -> Text(stringResource(R.string.home_tab_dms))
                    HomeTab.Settings -> Text(stringResource(R.string.home_tab_settings))
                }
            }
        },
    )
}

@MultiDevicePreviews
@Composable
private fun HomeScreenPreview() {
    ShineTheme(dynamicColor = false) {
        HomeScreen(
            uiState = HomeUiState(
                displayName = "Jane Doe",
                workspaces = listOf(
                    Workspace("1", "Default Workspace", isActive = true, "default"),
                ),
                selectedWorkspaceId = "1",
            ),
            selectedTab = HomeTab.Channels,
            onSelectTab = {},
            onSignOut = {},
            onSelectWorkspace = {},
            channelsContent = {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Channels Content")
                }
            },
            dmsContent = {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("DMs Content")
                }
            },
            settingsContent = {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Settings Content")
                }
            },
        )
    }
}
