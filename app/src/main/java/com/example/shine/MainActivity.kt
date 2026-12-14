package com.example.shine

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.shine.core.data.locale.AppLocaleManager
import com.example.shine.core.designsystem.theme.ShineTheme
import com.example.shine.core.model.AuthState
import com.example.shine.ui.navigation.AppViewModel
import com.example.shine.ui.navigation.ShineApp
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var appLocaleManager: AppLocaleManager

    private val appViewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        appViewModel.handleIntent(intent)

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
            }
        )

        setContent {
            ShineTheme {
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
