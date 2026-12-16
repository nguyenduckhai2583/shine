package com.example.shine.feature.alarm.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.shine.core.common.ui.UiText
import com.example.shine.core.common.util.TimeFormatter
import com.example.shine.core.model.Alarm
import com.example.shine.feature.alarm.R
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun AlarmItemCard(
    alarm: Alarm,
    locale: Locale,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentAlpha = if (alarm.isEnabled) 1f else 0.55f
    val clockTime = remember(alarm.hour, alarm.minute, locale) {
        TimeFormatter.formatClockTime(alarm.hour, alarm.minute, locale)
    }
    val repeatDaysText = remember(alarm.repeatDays, locale) {
        formatRepeatDays(alarm.repeatDays, locale)
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = clockTime,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                )
                if (alarm.label.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = alarm.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = repeatDaysText.asString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                )
            }

            IconButton(onClick = onDeleteClick) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.alarm_cd_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Switch(
                checked = alarm.isEnabled,
                onCheckedChange = onToggle,
            )
        }
    }
}

internal fun formatRepeatDays(
    days: Set<DayOfWeek>,
    locale: Locale = Locale.getDefault(),
): UiText {
    if (days.isEmpty()) return UiText.Resource(R.string.alarm_repeat_once)
    if (days.size == DayOfWeek.entries.size) return UiText.Resource(R.string.alarm_repeat_every_day)
    val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )
    if (days == weekdays) return UiText.Resource(R.string.alarm_repeat_weekdays)
    val weekends = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
    if (days == weekends) return UiText.Resource(R.string.alarm_repeat_weekends)

    val formatted = DayOfWeek.entries
        .filter { it in days }
        .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, locale) }
    return UiText.Raw(formatted)
}
