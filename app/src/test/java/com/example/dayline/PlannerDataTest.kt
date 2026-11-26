package com.example.dayline

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class PlannerDataTest {
    private fun item(kind: String = "task", date: String = "2026-11-23") =
        TaskEntity(title = "Test", date = date, time = "10:00", note = "", reminderMinutes = 15, kind = kind)

    @Test fun oneOffAndRepeatingDates() {
        val monday = LocalDate.parse("2026-11-23")
        assertTrue(item().occursOn(monday))
        assertFalse(item().occursOn(monday.plusDays(1)))
        val weekly = item("event").copy(repeatOption = 1)
        assertTrue(weekly.occursOn(monday.plusWeeks(2)))
        assertFalse(weekly.occursOn(monday.minusWeeks(1)))
        assertFalse(weekly.occursOn(monday.plusDays(1)))
        assertTrue(item("event").copy(repeatOption = 2).occursOn(monday.plusDays(3)))
        val yearly = item("special", "2024-02-29").copy(repeatYearly = true)
        assertTrue(yearly.occursOn(LocalDate.parse("2025-02-28")))
        assertFalse(yearly.occursOn(LocalDate.parse("2024-02-28")))
    }

    @Test fun reminderMovesToNextOccurrenceAndRespectsCompletion() {
        val now = LocalDate.parse("2026-11-23").atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertNull(item().nextReminder(now))
        assertNull(item().copy(isCompleted = true).nextReminder(now - 3600000))
        val next = item("event").copy(repeatOption = 1).nextReminder(now)
        val expected = LocalDate.parse("2026-11-30").atTime(9, 45).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals(expected, next)
        val special = item("special", "2026-11-24").copy(reminderOption = 1, repeatYearly = true)
        assertTrue(special.nextReminder(now)!! > now + 300L * 86400000)
    }

    @Test fun dailyReminderCanFallOnThePreviousDay() {
        val zone = ZoneId.systemDefault()
        val now = LocalDate.parse("2026-11-23").atTime(23, 58).atZone(zone).toInstant().toEpochMilli()
        val event = item("event").copy(time = "00:10", repeatOption = 2)
        val expected = LocalDate.parse("2026-11-24").atTime(23, 55).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expected, event.nextReminder(now))
    }

    @Test fun yearlyReminderKeepsLeapDayAndSkipsPastReminders() {
        val zone = ZoneId.systemDefault()
        val now = LocalDate.parse("2027-03-01").atStartOfDay(zone).toInstant().toEpochMilli()
        val birthday = item("special", "2024-02-29").copy(repeatYearly = true, reminderOption = 1)
        val expected = LocalDate.parse("2028-02-28").atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expected, birthday.nextReminder(now))
        assertNull(birthday.copy(repeatYearly = false).nextReminder(now))
    }

    @Test fun futureEntryDoesNotRemindBeforeItsFirstOccurrence() {
        val zone = ZoneId.systemDefault()
        val now = LocalDate.parse("2026-11-01").atStartOfDay(zone).toInstant().toEpochMilli()
        val expected = LocalDate.parse("2026-11-23").atTime(9, 45).atZone(zone).toInstant().toEpochMilli()
        listOf(0, 1, 2).forEach { repeat ->
            assertEquals(expected, item("event").copy(repeatOption = repeat).nextReminder(now))
        }
    }
}
