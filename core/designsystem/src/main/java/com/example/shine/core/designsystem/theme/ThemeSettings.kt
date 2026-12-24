package com.example.shine.core.designsystem.theme

import android.content.res.Configuration
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.core.util.Consumer
import com.example.shine.core.model.AppTheme
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.foundation.isSystemInDarkTheme as isComposeSystemInDarkTheme

data class ThemeSettings(
    val darkTheme: Boolean,
    val themeBrand: ShineThemeBrand = ShineThemeBrand.DEFAULT,
    val dynamicColor: Boolean = false,
) {
    companion object {
        fun default(systemDark: Boolean) = ThemeSettings(darkTheme = systemDark)
    }
}

fun AppTheme.toThemeSettings(systemDark: Boolean): ThemeSettings = when (this) {
    AppTheme.SYSTEM -> ThemeSettings(darkTheme = systemDark)
    AppTheme.LIGHT -> ThemeSettings(darkTheme = false)
    AppTheme.DARK -> ThemeSettings(darkTheme = true)
    AppTheme.OCEAN -> ThemeSettings(darkTheme = true, themeBrand = ShineThemeBrand.OCEAN)
}

val Configuration.isSystemInDarkTheme: Boolean
    get() = (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

fun ComponentActivity.isSystemInDarkTheme(): Flow<Boolean> = callbackFlow {
    channel.trySend(resources.configuration.isSystemInDarkTheme)
    val listener = Consumer<Configuration> { configuration ->
        channel.trySend(configuration.isSystemInDarkTheme)
    }
    addOnConfigurationChangedListener(listener)
    awaitClose { removeOnConfigurationChangedListener(listener) }
}
    .distinctUntilChanged()
    .conflate()

fun ComponentActivity.applyEdgeToEdge(darkTheme: Boolean) {
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(
            lightScrim = Color.TRANSPARENT,
            darkScrim = Color.TRANSPARENT,
        ) { darkTheme },
        navigationBarStyle = SystemBarStyle.auto(
            lightScrim = LightScrim,
            darkScrim = DarkScrim,
        ) { darkTheme },
    )
}

@Composable
fun ComponentActivity.ShineAppTheme(
    appTheme: AppTheme,
    content: @Composable () -> Unit,
) {
    val (darkTheme, themeBrand, dynamicColor) = appTheme.toThemeSettings(isComposeSystemInDarkTheme())
    LaunchedEffect(darkTheme) {
        applyEdgeToEdge(darkTheme)
    }
    ShineTheme(
        darkTheme = darkTheme,
        themeBrand = themeBrand,
        dynamicColor = dynamicColor,
        content = content,
    )
}

/**
 * Default light/dark navigation bar scrims from AndroidX EdgeToEdge.
 */
private val LightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
