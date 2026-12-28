package com.example.shine.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.shine.core.designsystem.component.PermissionSettingsDialog
import com.example.shine.core.model.AppLanguage
import com.example.shine.core.model.AppTheme

internal enum class SettingsDialog {
    NotificationSettings,
    Language,
    Theme,
}

@Composable
internal fun SettingsDialogs(
    activeDialog: SettingsDialog?,
    currentLanguage: AppLanguage,
    currentTheme: AppTheme,
    onOpenNotificationSettings: () -> Unit,
    onLanguageSelect: (AppLanguage) -> Unit,
    onThemeSelect: (AppTheme) -> Unit,
    onDismiss: () -> Unit,
) {
    when (activeDialog) {
        SettingsDialog.NotificationSettings -> PermissionSettingsDialog(
            title = stringResource(R.string.settings_notifications_dialog_title),
            message = stringResource(R.string.settings_notifications_dialog_message),
            onOpenSettings = onOpenNotificationSettings,
            onDismiss = onDismiss,
        )

        SettingsDialog.Language -> OptionSelectionDialog(
            title = stringResource(R.string.settings_language_dialog_title),
            options = AppLanguage.entries,
            selectedOption = currentLanguage,
            optionLabel = { languageDisplayName(it) },
            onSelectOption = onLanguageSelect,
            onDismiss = onDismiss,
        )

        SettingsDialog.Theme -> OptionSelectionDialog(
            title = stringResource(R.string.settings_theme_dialog_title),
            options = AppTheme.entries,
            selectedOption = currentTheme,
            optionLabel = { themeDisplayName(it) },
            onSelectOption = onThemeSelect,
            onDismiss = onDismiss,
        )

        null -> Unit
    }
}

@Composable
private fun <T> OptionSelectionDialog(
    title: String,
    options: List<T>,
    selectedOption: T,
    optionLabel: @Composable (T) -> String,
    onSelectOption: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                options.forEach { option ->
                    val selected = option == selectedOption
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected,
                                onClick = { onSelectOption(option) },
                                role = Role.RadioButton,
                            )
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = null,
                        )
                        Spacer(Modifier.size(12.dp))
                        Text(
                            text = optionLabel(option),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_language_cancel))
            }
        },
    )
}

@Composable
internal fun languageDisplayName(language: AppLanguage): String = when (language) {
    AppLanguage.SYSTEM -> stringResource(R.string.settings_language_system)
    AppLanguage.ENGLISH -> stringResource(R.string.settings_language_english)
    AppLanguage.VIETNAMESE -> stringResource(R.string.settings_language_vietnamese)
}

@Composable
internal fun themeDisplayName(theme: AppTheme): String = when (theme) {
    AppTheme.SYSTEM -> stringResource(R.string.settings_theme_system)
    AppTheme.LIGHT -> stringResource(R.string.settings_theme_light)
    AppTheme.DARK -> stringResource(R.string.settings_theme_dark)
    AppTheme.OCEAN -> stringResource(R.string.settings_theme_ocean)
}
