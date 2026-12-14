package com.example.shine.ui.theme

import android.content.res.Configuration
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.util.Consumer
import com.example.shine.core.designsystem.theme.ShineThemeBrand
import com.example.shine.core.model.AppTheme
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

internal data class ThemeSettings(
    val darkTheme: Boolean,
    val themeBrand: ShineThemeBrand = ShineThemeBrand.DEFAULT,
    val dynamicColor: Boolean = false,
) {
    companion object {
        fun default(systemDark: Boolean) = ThemeSettings(darkTheme = systemDark)
    }
}

internal fun AppTheme.toThemeSettings(systemDark: Boolean): ThemeSettings = when (this) {
    AppTheme.SYSTEM -> ThemeSettings(darkTheme = systemDark)
    AppTheme.LIGHT -> ThemeSettings(darkTheme = false)
    AppTheme.DARK -> ThemeSettings(darkTheme = true)
    AppTheme.OCEAN -> ThemeSettings(darkTheme = true, themeBrand = ShineThemeBrand.OCEAN)
}

internal val Configuration.isSystemInDarkTheme: Boolean
    get() = (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

internal fun ComponentActivity.isSystemInDarkTheme(): Flow<Boolean> = callbackFlow {
    channel.trySend(resources.configuration.isSystemInDarkTheme)
    val listener = Consumer<Configuration> { configuration ->
        channel.trySend(configuration.isSystemInDarkTheme)
    }
    addOnConfigurationChangedListener(listener)
    awaitClose { removeOnConfigurationChangedListener(listener) }
}
    .distinctUntilChanged()
    .conflate()

internal fun ComponentActivity.applyEdgeToEdge(darkTheme: Boolean) {
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(
            lightScrim = Color.TRANSPARENT,
            darkScrim = Color.TRANSPARENT,
            detectDarkMode = { darkTheme },
        ),
        navigationBarStyle = SystemBarStyle.auto(
            lightScrim = LightScrim,
            darkScrim = DarkScrim,
            detectDarkMode = { darkTheme },
        ),
    )
}

/**
 * Default light/dark navigation bar scrims from AndroidX EdgeToEdge.
 */
private val LightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
