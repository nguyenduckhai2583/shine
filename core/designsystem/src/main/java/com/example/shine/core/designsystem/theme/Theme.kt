package com.example.shine.core.designsystem.theme

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@VisibleForTesting
val LightDefaultColorScheme = lightColorScheme(
    primary = Blue40,
    onPrimary = Color.White,
    primaryContainer = Blue90,
    onPrimaryContainer = Blue30,
    secondary = SlateBlue40,
    onSecondary = Color.White,
    secondaryContainer = SlateBlue90,
    onSecondaryContainer = SlateBlue30,
    tertiary = Plum40,
    onTertiary = Color.White,
    tertiaryContainer = Plum90,
    onTertiaryContainer = Plum30,
    background = Neutral98,
    onBackground = Neutral10,
    surface = Neutral98,
    onSurface = Neutral10,
    surfaceVariant = NeutralVariant90,
    onSurfaceVariant = NeutralVariant30,
)

@VisibleForTesting
val DarkDefaultColorScheme = darkColorScheme(
    primary = Blue80,
    onPrimary = Blue10,
    primaryContainer = Blue30,
    onPrimaryContainer = Blue90,
    secondary = SlateBlue80,
    onSecondary = SlateBlue20,
    secondaryContainer = SlateBlue30,
    onSecondaryContainer = SlateBlue90,
    tertiary = Plum80,
    onTertiary = Plum20,
    tertiaryContainer = Plum30,
    onTertiaryContainer = Plum90,
    background = Neutral06,
    onBackground = Neutral90,
    surface = Neutral06,
    onSurface = Neutral90,
    surfaceVariant = NeutralVariant30,
    onSurfaceVariant = NeutralVariant80,
)

@VisibleForTesting
val OceanColorScheme = darkColorScheme(
    primary = OceanCyan80,
    onPrimary = OceanCyan20,
    primaryContainer = OceanCyan30,
    onPrimaryContainer = OceanCyan90,
    secondary = OceanTeal80,
    onSecondary = OceanTeal20,
    secondaryContainer = OceanTeal30,
    onSecondaryContainer = OceanTeal90,
    tertiary = OceanSky80,
    onTertiary = OceanSky20,
    tertiaryContainer = OceanSky30,
    onTertiaryContainer = OceanSky90,
    background = OceanNeutral04,
    onBackground = OceanNeutral90,
    surface = OceanNeutral06,
    onSurface = OceanNeutral90,
    surfaceVariant = OceanNeutral20,
    onSurfaceVariant = OceanNeutral80,
    surfaceContainer = OceanNeutral10,
    surfaceContainerHigh = OceanNeutral12,
)

/**
 * Supported visual theme brands in the Shine design system.
 */
enum class ShineThemeBrand {
    DEFAULT,
    OCEAN,
}

/**
 * Shine theme following Material 3 & Now in Android theming conventions.
 *
 * @param darkTheme Whether the theme should use a dark color scheme.
 * @param themeBrand Which visual brand palette to apply.
 * @param dynamicColor Whether dynamic theming (Material You, Android 12+) is enabled when
 *   [themeBrand] is [ShineThemeBrand.DEFAULT].
 */
@Composable
fun ShineTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeBrand: ShineThemeBrand = ShineThemeBrand.DEFAULT,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = remember(context, darkTheme, themeBrand, dynamicColor) {
        when (themeBrand) {
            ShineThemeBrand.OCEAN -> OceanColorScheme

            ShineThemeBrand.DEFAULT -> when {
                dynamicColor && supportsDynamicTheming() -> {
                    if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                }

                darkTheme -> DarkDefaultColorScheme

                else -> LightDefaultColorScheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S)
fun supportsDynamicTheming(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
