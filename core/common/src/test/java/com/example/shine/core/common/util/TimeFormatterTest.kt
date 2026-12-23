package com.example.shine.core.common.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.text.DateFormat
import java.time.Instant
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale

class TimeFormatterTest {

    private val fixedNow = 1_700_000_000L

    @Test
    fun formatTimeAgo_nullOrNonPositive_returnsEmpty() {
        assertEquals("", TimeFormatter.formatTimeAgo(null, nowSeconds = fixedNow))
        assertEquals("", TimeFormatter.formatTimeAgo(0L, nowSeconds = fixedNow))
        assertEquals("", TimeFormatter.formatTimeAgo(-100L, nowSeconds = fixedNow))
    }

    @Test
    fun formatTimeAgo_lessThan60Seconds_returnsJustNow() {
        assertEquals("Just now", TimeFormatter.formatTimeAgo(fixedNow, nowSeconds = fixedNow))
        assertEquals("Just now", TimeFormatter.formatTimeAgo(fixedNow - 30, nowSeconds = fixedNow))
        assertEquals("Just now", TimeFormatter.formatTimeAgo(fixedNow - 59, nowSeconds = fixedNow))
    }

    @Test
    fun formatTimeAgo_between1And59Minutes_returnsMinutesAgo() {
        assertEquals("1m ago", TimeFormatter.formatTimeAgo(fixedNow - 60, nowSeconds = fixedNow))
        assertEquals("5m ago", TimeFormatter.formatTimeAgo(fixedNow - 300, nowSeconds = fixedNow))
        assertEquals("59m ago", TimeFormatter.formatTimeAgo(fixedNow - 3599, nowSeconds = fixedNow))
    }

    @Test
    fun formatTimeAgo_between1And23Hours_returnsHoursAgo() {
        assertEquals("1h ago", TimeFormatter.formatTimeAgo(fixedNow - 3600, nowSeconds = fixedNow))
        assertEquals("2h ago", TimeFormatter.formatTimeAgo(fixedNow - 7200, nowSeconds = fixedNow))
        assertEquals("23h ago", TimeFormatter.formatTimeAgo(fixedNow - 86399, nowSeconds = fixedNow))
    }

    @Test
    fun formatTimeAgo_between1And6Days_returnsDaysAgo() {
        assertEquals("1d ago", TimeFormatter.formatTimeAgo(fixedNow - 86400, nowSeconds = fixedNow))
        assertEquals("6d ago", TimeFormatter.formatTimeAgo(fixedNow - (86400 * 6), nowSeconds = fixedNow))
    }

    @Test
    fun formatTimeAgo_7DaysOrMore_returnsShortFormattedDate() {
        val targetSeconds = fixedNow - (86400 * 10)
        val expected = DateFormat.getDateInstance(DateFormat.SHORT).format(Date(targetSeconds * 1000))
        assertEquals(expected, TimeFormatter.formatTimeAgo(targetSeconds, nowSeconds = fixedNow))
    }

    @Test
    fun formatDateTime_formatsCorrectly() {
        assertEquals("", TimeFormatter.formatDateTime(null))
        assertEquals("", TimeFormatter.formatDateTime(0L))

        val seconds = 1_700_000_000L
        val expected = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(seconds * 1000))
        assertEquals(expected, TimeFormatter.formatDateTime(seconds))
    }

    @Test
    fun formatClockTime_formatsWithLeadingZeros() {
        assertEquals("00:05", TimeFormatter.formatClockTime(0, 5, Locale.US))
        assertEquals("07:30", TimeFormatter.formatClockTime(7, 30, Locale.US))
        assertEquals("23:59", TimeFormatter.formatClockTime(23, 59, Locale.US))
    }

    @Test
    fun formatDuration_handlesNegativeZeroAndMinutes() {
        assertEquals("00:00", TimeFormatter.formatDuration(-5_000L))
        assertEquals("00:00", TimeFormatter.formatDuration(0L))
        assertEquals("00:59", TimeFormatter.formatDuration(59_999L))
        assertEquals("01:05", TimeFormatter.formatDuration(65_000L))
        assertEquals("60:00", TimeFormatter.formatDuration(3_600_000L))
    }

    @Test
    fun formatFileTimestamp_formatsInProvidedZone() {
        val millis = Instant.parse("2026-04-15T08:09:05Z").toEpochMilli()
        assertEquals("20260415_080905", TimeFormatter.formatFileTimestamp(millis, ZoneOffset.UTC))
    }

    @Test
    fun formatShortDateTime_formatsInProvidedLocaleAndZone() {
        val millis = Instant.parse("2026-04-15T08:09:05Z").toEpochMilli()
        assertEquals(
            "15/04 08:09:05",
            TimeFormatter.formatShortDateTime(millis, Locale.US, ZoneOffset.UTC),
        )
    }
}
