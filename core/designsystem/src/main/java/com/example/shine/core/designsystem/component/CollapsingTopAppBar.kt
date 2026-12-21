package com.example.shine.core.designsystem.component

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.shine.core.designsystem.theme.ShineTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollapsingTopAppBar(
    title: String,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    background: (@Composable BoxScope.() -> Unit)? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val collapseFraction = scrollBehavior.state.collapsedFraction.coerceIn(0f, 1f)
    val defaultColors = TopAppBarDefaults.topAppBarColors()
    val contentColor = if (background != null) {
        lerp(Color.White, defaultColors.titleContentColor, collapseFraction)
    } else {
        defaultColors.titleContentColor
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .background(defaultColors.scrolledContainerColor),
    ) {
        if (background != null && collapseFraction < 1f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .blur(radius = 16.dp * collapseFraction)
                    .graphicsLayer { alpha = 1f - collapseFraction },
                content = background,
            )

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = 1f - collapseFraction }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Black.copy(alpha = 0.55f),
                            ),
                        ),
                    ),
            )
        }

        LargeTopAppBar(
            title = {
                Column {
                    Text(
                        text = title,
                        color = contentColor,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.9f),
                            modifier = Modifier.graphicsLayer {
                                alpha = (1f - collapseFraction).coerceIn(0f, 1f)
                            },
                        )
                    }
                }
            },
            navigationIcon = navigationIcon,
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
                navigationIconContentColor = contentColor,
                actionIconContentColor = contentColor,
            ),
            scrollBehavior = scrollBehavior,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun CollapsingTopAppBarPreview() {
    ShineTheme {
        CollapsingTopAppBar(
            title = "Carpathian Mountains",
            subtitle = "Scenic landscape",
            scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(),
            background = {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF1B4332), Color(0xFF52B788)),
                            ),
                        ),
                )
            },
            navigationIcon = {
                IconButton(onClick = {}) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                    )
                }
            },
        )
    }
}
