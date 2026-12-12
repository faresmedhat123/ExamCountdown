package com.examcountdown.app.notifications

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderScheduleTest {
    @Test fun choosesTodayWhenConfiguredTimeIsStillAhead() {
        val now = LocalDateTime.of(2026, 11, 17, 8, 30)
        assertEquals(LocalDateTime.of(2026, 11, 17, 9, 15), ReminderSchedule.nextOccurrence(now, 555))
    }

    @Test fun movesEqualOrPastReminderToTomorrow() {
        val now = LocalDateTime.of(2026, 11, 17, 9, 15)
        assertEquals(LocalDateTime.of(2026, 11, 18, 9, 15), ReminderSchedule.nextOccurrence(now, 555))
        assertEquals(LocalDateTime.of(2026, 11, 18, 8, 0), ReminderSchedule.nextOccurrence(now, 480))
    }

    @Test fun clampsInvalidMinutes() {
        val now = LocalDateTime.of(2026, 11, 17, 8, 0)
        assertEquals(LocalDateTime.of(2026, 11, 17, 23, 59), ReminderSchedule.nextOccurrence(now, 5000))
    }
}
