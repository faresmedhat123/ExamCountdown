package com.examcountdown.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StatisticsTest {
    @Test fun countdownHandlesPastAndFutureDates() {
        val today = LocalDate.of(2026, 11, 16)
        assertEquals(5, CountdownCalculator.daysRemaining(today.plusDays(5), today))
        assertEquals(0, CountdownCalculator.daysRemaining(today.minusDays(1), today))
    }
    @Test fun completionPercentIsSafeForEmptyOrOutOfRangeValues() {
        assertEquals(0, CompletionCalculator.percentage(0, 0))
        assertEquals(100, CompletionCalculator.percentage(9, 3))
        assertEquals(0, CompletionCalculator.percentage(-2, 3))
    }
    @Test fun studiedHoursIgnoreInvalidEntries() {
        assertEquals(3.5, CompletionCalculator.totalHours(listOf(1.5, 2.0, -1.0, Double.NaN)), .001)
    }
}
