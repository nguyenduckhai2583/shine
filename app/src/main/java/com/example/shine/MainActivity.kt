package com.example.shine

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.shine.core.ads.AdConsentManager
import com.example.shine.core.data.locale.AppLocaleManager
import com.example.shine.core.designsystem.theme.ShineTheme
import com.example.shine.core.model.AuthState
import com.example.shine.ui.navigation.AppViewModel
import com.example.shine.ui.navigation.ShineApp
import com.example.shine.ui.theme.ThemeSettings
import com.example.shine.ui.theme.applyEdgeToEdge
import com.example.shine.ui.theme.isSystemInDarkTheme
import com.example.shine.ui.theme.toThemeSettings
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var appLocaleManager: AppLocaleManager

    @Inject
    lateinit var adConsentManager: AdConsentManager

    private val appViewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        appViewModel.handleIntent(intent)
        adConsentManager.gatherConsent(this)

        var themeSettings by mutableStateOf(
            ThemeSettings.default(resources.configuration.isSystemInDarkTheme),
        )

        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    isSystemInDarkTheme(),
                    appViewModel.appTheme,
                ) { systemDark, appTheme ->
                    appTheme.toThemeSettings(systemDark)
                }
                    .onEach { themeSettings = it }
                    .map { it.darkTheme }
                    .distinctUntilChanged()
                    .collect(::applyEdgeToEdge)
            }
        }

        val content: View = findViewById(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(
            object : ViewTreeObserver.OnPreDrawListener {
                override fun onPreDraw(): Boolean {
                    return if (appViewModel.authState.value !is AuthState.Initializing) {
                        content.viewTreeObserver.removeOnPreDrawListener(this)
                        true
                    } else {
                        false
                    }
                }
            },
        )

        setContent {
            ShineTheme(
                darkTheme = themeSettings.darkTheme,
                themeBrand = themeSettings.themeBrand,
                dynamicColor = themeSettings.dynamicColor,
            ) {
                ShineApp(viewModel = appViewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        appLocaleManager.refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        appViewModel.handleIntent(intent)
    }
}
