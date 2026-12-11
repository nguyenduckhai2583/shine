package com.example.shine.core.common.util

import java.text.DateFormat
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

object TimeFormatter {

    private val clockTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern(DateFormatConstants.TIME_24H)

    fun formatTimeAgo(
        seconds: Long?,
        nowSeconds: Long = System.currentTimeMillis() / 1000,
    ): String {
        if ((seconds == null) || (seconds <= 0L)) return ""
        val diff = (nowSeconds - seconds).coerceAtLeast(0)
        return when {
            diff < 60 -> "Just now"
            diff < 3600 -> "${diff / 60}m ago"
            diff < 86400 -> "${diff / 3600}h ago"
            diff < (86400 * 7) -> "${diff / 86400}d ago"
            else -> DateFormat.getDateInstance(DateFormat.SHORT).format(Date(seconds * 1000))
        }
    }

    fun formatDateTime(seconds: Long?): String {
        if ((seconds == null) || (seconds <= 0L)) return ""
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(seconds * 1000))
    }

    fun formatClockTime(
        hour: Int,
        minute: Int,
        locale: Locale = Locale.getDefault(),
    ): String = LocalTime.of(hour, minute)
        .format(clockTimeFormatter.withLocale(locale))
}
