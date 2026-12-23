package com.example.shine.ui.navigation

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.shine.R
import com.example.shine.core.ads.ui.LocalBannerAdState
import com.example.shine.core.model.AuthState
import com.example.shine.core.navigation.AuthenticatedNavKey
import com.example.shine.core.navigation.EntryProviderInstaller
import com.example.shine.core.navigation.LocalSharedTransitionScope
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.core.navigation.rememberAppNavigator
import com.example.shine.feature.auth.api.SignInNavKey
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.workspace.api.WorkspaceListNavKey
import com.example.shine.ui.ads.AdsViewModel
import com.example.shine.ui.update.InAppUpdateOverlay

@Composable
fun ShineApp(
    viewModel: AppViewModel = hiltViewModel(),
    adsViewModel: AdsViewModel = hiltViewModel(),
) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val deepLinkResult by viewModel.deepLinkResult.collectAsStateWithLifecycle()
    val isOffline by viewModel.isOffline.collectAsStateWithLifecycle()
    val bannerAdState by adsViewModel.bannerAdState.collectAsStateWithLifecycle()

    ReportDrawnWhen { authState != AuthState.Initializing }

    CompositionLocalProvider(LocalBannerAdState provides bannerAdState) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .semantics { testTagsAsResourceId = true },
        ) {
            if (authState != AuthState.Initializing) {
                ShineNavDisplay(
                    authState = authState,
                    deepLinkResult = deepLinkResult,
                    onDeepLinkConsumed = viewModel::onDeepLinkConsumed,
                    entryProviderInstallers = viewModel.entryProviderInstallers,
                )
            }

            AnimatedVisibility(
                visible = isOffline,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding(),
                    shadowElevation = 4.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.error_no_internet),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }

            InAppUpdateOverlay(
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun ShineNavDisplay(
    authState: AuthState,
    deepLinkResult: DeepLinkResult?,
    onDeepLinkConsumed: () -> Unit,
    entryProviderInstallers: Set<EntryProviderInstaller>,
) {
    val initialKey = remember {
        when (authState) {
            AuthState.Authenticated -> HomeNavKey
            AuthState.SelectWorkspace -> WorkspaceListNavKey
            else -> SignInNavKey
        }
    }
    val backStack = rememberNavBackStack(initialKey)
    val navigator = rememberAppNavigator(
        backStack = backStack,
        authState = authState,
    )

    LaunchedEffect(authState) {
        when (authState) {
            AuthState.Unauthenticated -> navigator.resetTo(SignInNavKey)

            AuthState.SelectWorkspace -> navigator.resetTo(WorkspaceListNavKey)

            AuthState.Authenticated -> {
                if (navigator.currentKey !is AuthenticatedNavKey) {
                    navigator.resetTo(HomeNavKey)
                }
            }

            AuthState.Initializing -> Unit
        }
    }

    LaunchedEffect(deepLinkResult) {
        val result = deepLinkResult ?: return@LaunchedEffect
        when (result) {
            is DeepLinkResult.Replace -> navigator.setBackStack(result.keys)
            is DeepLinkResult.Push -> result.keys.forEach { navigator.navigate(it) }
        }
        onDeepLinkConsumed()
    }

    val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>()
    val resolvedEntryProvider = remember(entryProviderInstallers, navigator) {
        entryProvider {
            entryProviderInstallers.forEach { installer ->
                installer.install(this, navigator)
            }
        }
    }

    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
            NavDisplay(
                backStack = navigator.backStack,
                onBack = { navigator.pop() },
                sceneStrategies = listOf(listDetailStrategy),
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                    rememberResultEventBusNavEntryDecorator(),
                ),
                entryProvider = resolvedEntryProvider,
            )
        }
    }
}
