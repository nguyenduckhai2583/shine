package com.example.shine.feature.dm.bubble

import android.content.Context
import android.content.Intent
import android.content.LocusId
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shine.core.data.repository.ThemeRepository
import com.example.shine.core.designsystem.theme.ShineAppTheme
import com.example.shine.core.model.AppTheme
import com.example.shine.feature.dm.DirectMessageDetailRoute
import com.example.shine.feature.dm.DirectMessageDetailViewModel
import com.example.shine.feature.dm.lock.DmLockGate
import com.example.shine.feature.shortcut.api.ShortcutConstants
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class DmBubbleActivity : ComponentActivity() {

    @Inject
    lateinit var themeRepository: ThemeRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val dmId = intent.getStringExtra(EXTRA_DM_ID)?.takeIf { it.isNotBlank() }
        if (dmId == null) {
            finish()
            return
        }
        val messageId = intent.getStringExtra(EXTRA_MESSAGE_ID)?.takeIf { it.isNotBlank() }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            setLocusContext(LocusId("${ShortcutConstants.SHARE_DM_ID_PREFIX}$dmId"), null)
        }

        setContent {
            val appTheme by themeRepository.appTheme.collectAsStateWithLifecycle(
                initialValue = AppTheme.SYSTEM,
            )
            ShineAppTheme(appTheme = appTheme) {
                DmLockGate {
                    val viewModel =
                        hiltViewModel<DirectMessageDetailViewModel, DirectMessageDetailViewModel.Factory>(
                            key = "$dmId:${messageId.orEmpty()}",
                        ) { factory ->
                            factory.create(
                                dmId = dmId,
                                messageId = messageId,
                            )
                        }
                    DirectMessageDetailRoute(
                        viewModel = viewModel,
                        isInBubble = true,
                    )
                }
            }
        }
    }

    internal companion object {
        internal const val EXTRA_DM_ID = "extra_dm_id"
        internal const val EXTRA_MESSAGE_ID = "extra_message_id"

        fun createIntent(
            context: Context,
            dmId: String,
            messageId: String? = null,
        ): Intent = Intent(context, DmBubbleActivity::class.java).apply {
            putExtra(EXTRA_DM_ID, dmId)
            messageId?.takeIf { it.isNotBlank() }?.let { putExtra(EXTRA_MESSAGE_ID, it) }
        }
    }
}
