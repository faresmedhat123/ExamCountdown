package com.examcountdown.app.domain

import java.time.LocalDate

object CountdownCalculator {
    fun daysRemaining(examDate: LocalDate, today: LocalDate): Long =
        java.time.temporal.ChronoUnit.DAYS.between(today, examDate).coerceAtLeast(0)
}

object CompletionCalculator {
    fun percentage(completed: Int, total: Int): Int =
        if (total <= 0) 0 else (completed.coerceIn(0, total) * 100 / total)

    fun totalHours(hours: List<Double>): Double = hours.filter { it.isFinite() && it > 0 }.sum()
}
