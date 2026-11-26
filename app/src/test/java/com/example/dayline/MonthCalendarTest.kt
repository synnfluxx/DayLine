package com.example.dayline

import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class MonthCalendarTest {
    @Test fun novemberIncludesNeighbouringDaysAndStartsOnMonday() {
        val days = monthDays(YearMonth.of(2026, 11))
        assertEquals(42, days.size)
        assertEquals(LocalDate.of(2026, 10, 26), days.first())
        assertEquals(LocalDate.of(2026, 12, 6), days.last())
        assertEquals(30, days.count { it.monthValue == 11 })
        assertTrue(days.chunked(7).all { it.first().dayOfWeek == DayOfWeek.MONDAY })
    }

    @Test fun leapFebruaryAndYearBoundary() {
        assertTrue(monthDays(YearMonth.of(2028, 2)).contains(LocalDate.of(2028, 2, 29)))
        val december = monthDays(YearMonth.of(2026, 12))
        assertEquals(2027, december.last().year)
        val mondayMonth = monthDays(YearMonth.of(2027, 2))
        assertEquals(LocalDate.of(2027, 2, 1), mondayMonth.first())
    }
}
