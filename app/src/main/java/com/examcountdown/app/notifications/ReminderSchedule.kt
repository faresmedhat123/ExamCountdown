package com.examcountdown.app.notifications

import java.time.LocalDateTime

object ReminderSchedule {
    fun nextOccurrence(now: LocalDateTime, minuteOfDay: Int): LocalDateTime {
        val safeMinute = minuteOfDay.coerceIn(0, 1439)
        var next = now.toLocalDate().atStartOfDay().plusMinutes(safeMinute.toLong())
        if (!next.isAfter(now)) next = next.plusDays(1)
        return next
    }
}
