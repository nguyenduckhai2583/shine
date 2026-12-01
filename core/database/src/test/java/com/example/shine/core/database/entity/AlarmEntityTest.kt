package com.example.shine.core.database.entity

import com.example.shine.core.model.Alarm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class AlarmEntityTest {

    @Test
    fun toEntityAndToDomain_emptyRepeatDays_roundTripsWithZeroBitmask() {
        val alarm = Alarm(
            id = "alarm-1",
            hour = 7,
            minute = 30,
            label = "Standup",
            isEnabled = true,
            repeatDays = emptySet(),
        )

        val entity = alarm.toEntity()
        assertEquals(0, entity.repeatDaysBitmask)
        assertEquals(alarm, entity.toDomain())
    }

    @Test
    fun toEntityAndToDomain_allDays_roundTripsAllSevenBits() {
        val allDays = DayOfWeek.entries.toSet()
        val alarm = Alarm(
            id = "alarm-2",
            hour = 6,
            minute = 0,
            label = "Daily",
            isEnabled = false,
            repeatDays = allDays,
        )

        val entity = alarm.toEntity()
        assertEquals(0b111_1111, entity.repeatDaysBitmask)
        assertEquals(alarm, entity.toDomain())
    }

    @Test
    fun toEntityAndToDomain_specificSubset_roundTripsAccurately() {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY, DayOfWeek.SUNDAY)
        val alarm = Alarm(
            id = "alarm-3",
            hour = 22,
            minute = 45,
            label = "Wind down",
            isEnabled = true,
            repeatDays = days,
        )

        val entity = alarm.toEntity()
        assertEquals((1 shl 0) or (1 shl 3) or (1 shl 6), entity.repeatDaysBitmask)
        assertEquals(alarm, entity.toDomain())
    }

    @Test
    fun toDomain_ignoresUnknownHighBitsInBitmask() {
        val entity = AlarmEntity(
            id = "alarm-4",
            hour = 8,
            minute = 15,
            label = "Test",
            isEnabled = true,
            repeatDaysBitmask = (1 shl 10) or (1 shl 0), // unknown bit + Monday
        )

        val domain = entity.toDomain()
        assertEquals(setOf(DayOfWeek.MONDAY), domain.repeatDays)
        assertTrue(domain.isRepeating)
    }
}
