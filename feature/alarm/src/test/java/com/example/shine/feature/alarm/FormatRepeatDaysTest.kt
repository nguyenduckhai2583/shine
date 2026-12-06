package com.example.shine.feature.alarm

import com.example.shine.core.common.ui.UiText
import com.example.shine.feature.alarm.components.formatRepeatDays
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.util.Locale

class FormatRepeatDaysTest {

    @Test
    fun emptySet_returnsOnceResource() {
        assertEquals(
            UiText.Resource(R.string.alarm_repeat_once),
            formatRepeatDays(emptySet(), Locale.US),
        )
    }

    @Test
    fun allDays_returnsEveryDayResource() {
        assertEquals(
            UiText.Resource(R.string.alarm_repeat_every_day),
            formatRepeatDays(DayOfWeek.entries.toSet(), Locale.US),
        )
    }

    @Test
    fun mondayToFriday_returnsWeekdaysResource() {
        val weekdays = setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
        )
        assertEquals(
            UiText.Resource(R.string.alarm_repeat_weekdays),
            formatRepeatDays(weekdays, Locale.US),
        )
    }

    @Test
    fun saturdayAndSunday_returnsWeekendsResource() {
        val weekends = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        assertEquals(
            UiText.Resource(R.string.alarm_repeat_weekends),
            formatRepeatDays(weekends, Locale.US),
        )
    }

    @Test
    fun customSubset_returnsOrderedShortNames() {
        val days = setOf(DayOfWeek.FRIDAY, DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)
        assertEquals(
            UiText.Raw("Mon, Wed, Fri"),
            formatRepeatDays(days, Locale.US),
        )
    }
}
