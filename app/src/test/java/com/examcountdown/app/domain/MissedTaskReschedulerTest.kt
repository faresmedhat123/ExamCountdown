package com.examcountdown.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MissedTaskReschedulerTest {
    private val today = LocalDate.of(2026, 5, 1)
    private val missed = PlanTask(7, 1, 9, today.minusDays(1), 2.0, TaskStatus.MISSED)

    @Test fun movesMissedWorkToFirstEligibleDayWithCapacity() {
        val next = MissedTaskRescheduler.reschedule(missed, today, listOf(today, today.plusDays(1)), 4.0, mapOf(today to 3.0))
        assertEquals(today, next?.date)
        assertEquals(1.0, next?.hours ?: 0.0, .001)
        assertEquals(TaskStatus.RESCHEDULED, next?.status)
    }

    @Test fun doesNotRescheduleWhenCapacityIsUnavailable() {
        assertNull(MissedTaskRescheduler.reschedule(missed, today, listOf(today), 4.0, mapOf(today to 4.0)))
    }
}
