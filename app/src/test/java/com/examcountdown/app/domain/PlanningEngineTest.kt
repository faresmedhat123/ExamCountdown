package com.examcountdown.app.domain

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class PlanningEngineTest {
    private val today = LocalDate.of(2026, 1, 5)
    @Test fun skipsRestDayAndReservesRevisionDay() {
        val subject = PlanSubject(1, "DB", today.plusDays(5), 3)
        val result = PlanningEngine.generatePlan(listOf(subject), listOf(PlanTopic(1, 1, "Topic", 10.0, 0)), emptyList(), PlannerSettings(2.0, setOf(DayOfWeek.WEDNESDAY)), 1.0, today)
        assertTrue(result.tasks.none { it.date.dayOfWeek == DayOfWeek.WEDNESDAY })
        assertTrue(result.tasks.none { it.date == subject.examDate.minusDays(1) })
    }
    @Test fun distributesHoursProportionallyByWeight() {
        val subjects = listOf(PlanSubject(1, "A", today.plusDays(5), 1), PlanSubject(2, "B", today.plusDays(5), 3))
        val topics = listOf(PlanTopic(1, 1, "a", 10.0, 0), PlanTopic(2, 2, "b", 10.0, 0))
        val result = PlanningEngine.generatePlan(subjects, topics, emptyList(), PlannerSettings(4.0, emptySet()), 1.0, today)
        val firstDay = result.tasks.filter { it.date == today }.groupBy { it.subjectId }.mapValues { it.value.sumOf(PlanTask::hours) }
        assertEquals(1.0, firstDay[1L]!!, .5)
        assertEquals(3.0, firstDay[2L]!!, .5)
    }
    @Test fun reportsShortageAndSuggestsDailyHours() {
        val result = PlanningEngine.generatePlan(listOf(PlanSubject(1, "DB", today.plusDays(3), 2)), listOf(PlanTopic(1, 1, "Large", 20.0, 0)), emptyList(), PlannerSettings(2.0, emptySet()), 1.0, today)
        assertEquals("DB", result.warnings.single().subject)
        assertTrue(result.warnings.single().extraHours > 0)
    }
    @Test fun preservesPastTasksAndDoneFutureTasks() {
        val keep = listOf(PlanTask(1, 1, 1, today.minusDays(1), 1.0), PlanTask(2, 1, 1, today, 1.0, TaskStatus.DONE))
        val result = PlanningEngine.generatePlan(emptyList(), emptyList(), keep + PlanTask(3, 1, 1, today, 2.0), PlannerSettings(), 1.0, today)
        assertTrue(result.tasks.containsAll(keep))
        assertFalse(result.tasks.any { it.id == 3L })
    }
    @Test fun speedRatioClampsAndUsesEma() {
        assertEquals(1.45, SpeedRatioCalculator.update(1.0, 100.0, 1.0), .0001)
        assertEquals(.85, SpeedRatioCalculator.update(1.0, .01, 1.0), .0001)
    }
    @Test fun streakCountsConsecutiveDaysEndingTodayOrYesterday() {
        assertEquals(3, StudyStreakCalculator.streak(setOf(today, today.minusDays(1), today.minusDays(2)), today))
        assertEquals(1, StudyStreakCalculator.streak(setOf(today.minusDays(1)), today))
    }
    @Test fun missedDetectorOnlyChangesOldPendingTasks() {
        val tasks = listOf(PlanTask(1, 1, 1, today.minusDays(1), 1.0), PlanTask(2, 1, 1, today.minusDays(1), 1.0, TaskStatus.DONE), PlanTask(3, 1, 1, today, 1.0), PlanTask(4, 1, 1, today.minusDays(1), 1.0, TaskStatus.RESCHEDULED))
        assertEquals(TaskStatus.MISSED, MissedTaskDetector.detect(tasks, today)[0].status)
        assertEquals(TaskStatus.DONE, MissedTaskDetector.detect(tasks, today)[1].status)
        assertEquals(TaskStatus.PENDING, MissedTaskDetector.detect(tasks, today)[2].status)
        assertEquals(TaskStatus.MISSED, MissedTaskDetector.detect(tasks, today)[3].status)
    }
    @Test fun completedHoursAreSubtractedBeforeFuturePlanning() {
        val subject = PlanSubject(1, "DB", today.plusDays(5), 2)
        val topic = PlanTopic(1, 1, "Topic", 4.0, 0)
        val done = PlanTask(1, 1, 1, today.minusDays(1), 4.0, TaskStatus.DONE)
        val result = PlanningEngine.generatePlan(listOf(subject), listOf(topic), listOf(done), PlannerSettings(5.0, emptySet()), 1.0, today)
        assertTrue(result.tasks.none { it.status == TaskStatus.PENDING })
    }
    @Test fun dailyHoursAreNeverExceeded() {
        val subjects = listOf(PlanSubject(1, "A", today.plusDays(8), 5), PlanSubject(2, "B", today.plusDays(8), 5))
        val topics = listOf(PlanTopic(1, 1, "A", 8.0, 0), PlanTopic(2, 2, "B", 8.0, 0))
        val result = PlanningEngine.generatePlan(subjects, topics, emptyList(), PlannerSettings(3.0, emptySet()), 1.0, today)
        result.tasks.groupBy { it.date }.forEach { (_, tasks) -> assertTrue(tasks.sumOf { it.hours } <= 3.0) }
    }
    @Test fun keepsIndividuallyRescheduledTaskAndUsesItsDailyCapacity() {
        val subject = PlanSubject(1, "A", today.plusDays(5), 3)
        val topic = PlanTopic(1, 1, "Topic", 5.0, 0)
        val moved = PlanTask(7, 1, 1, today, 1.5, TaskStatus.RESCHEDULED)
        val plan = PlanningEngine.generatePlan(listOf(subject), listOf(topic), listOf(moved), PlannerSettings(3.0, emptySet()), 1.0, today)
        assertTrue(plan.tasks.contains(moved))
        assertTrue(plan.tasks.filter { it.date == today }.sumOf { it.hours } <= 3.0)
        assertTrue(plan.tasks.filter { it.status == TaskStatus.PENDING }.sumOf { it.hours } <= 3.5)
    }
    @Test fun zeroAvailableDaysStillProducesShortageWarning() {
        val exam = today.plusDays(1)
        val result = PlanningEngine.generatePlan(listOf(PlanSubject(1, "A", exam, 2)), listOf(PlanTopic(1, 1, "T", 2.0, 0)), emptyList(), PlannerSettings(5.0, emptySet()), 1.0, today)
        assertEquals(2.0, result.warnings.single().extraHours, .01)
    }
}
