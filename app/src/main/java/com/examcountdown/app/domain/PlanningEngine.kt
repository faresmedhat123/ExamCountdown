package com.examcountdown.app.domain

import java.time.DayOfWeek
import java.time.LocalDate

enum class TaskStatus { PENDING, DONE, MISSED, RESCHEDULED }
data class PlanSubject(val id: Long, val name: String, val examDate: LocalDate, val difficulty: Int)
data class PlanTopic(
    val id: Long,
    val subjectId: Long,
    val title: String,
    val estimatedHours: Double,
    val orderIndex: Int,
    val isDone: Boolean = false
)

data class PlanTask(
    val id: Long,
    val subjectId: Long,
    val topicId: Long,
    val date: LocalDate,
    val hours: Double,
    val status: TaskStatus = TaskStatus.PENDING
)

data class PlannerSettings(
    val dailyStudyHours: Double = 5.0,
    val restDays: Set<DayOfWeek> = setOf(DayOfWeek.FRIDAY)
)

data class ShortageWarning(
    val subject: String,
    val extraHours: Double,
    val examDate: LocalDate,
    val suggestedDailyHours: Double
)

data class PlanResult(val tasks: List<PlanTask>, val warnings: List<ShortageWarning>)

object PlanningEngine {
    fun generatePlan(
        subjects: List<PlanSubject>,
        topics: List<PlanTopic>,
        existingTasks: List<PlanTask>,
        settings: PlannerSettings,
        speedRatio: Double,
        today: LocalDate
    ): PlanResult {
        val future = existingTasks.filterNot { it.date >= today && it.status == TaskStatus.PENDING }
        val unfinished = topics.filterNot { it.isDone }.groupBy { it.subjectId }
        val remaining = unfinished.mapValues { (subjectId, ts) ->
            ts.sumOf { topic ->
                val accounted =
                    existingTasks.filter { it.topicId == topic.id && (it.status == TaskStatus.DONE || (it.status == TaskStatus.RESCHEDULED && it.date >= today)) }
                        .sumOf { it.hours }
                (topic.estimatedHours * speedRatio.coerceIn(.5, 2.5) - accounted).coerceAtLeast(0.0)
            }
        }.toMutableMap()
        val warnings = subjects.mapNotNull { subject ->
            val hours = remaining[subject.id] ?: 0.0
            if (hours <= 0 || subject.examDate <= today) null else {
                val availableDays = generateSequence(today) { it.plusDays(1) }.takeWhile {
                    it.isBefore(
                        subject.examDate.minusDays(1)
                    )
                }.count { it.dayOfWeek !in settings.restDays }
                val capacity = availableDays * settings.dailyStudyHours
                if (hours > capacity) ShortageWarning(
                    subject.name,
                    hours - capacity,
                    subject.examDate,
                    if (availableDays == 0) hours else hours / availableDays
                ) else null
            }
        }
        val generated = mutableListOf<PlanTask>()
        var id = (existingTasks.maxOfOrNull { it.id } ?: 0L) + 1
        val cursors =
            unfinished.mapValues { it.value.sortedBy(PlanTopic::orderIndex).toMutableList() }
                .toMutableMap()
        var cursorHours = mutableMapOf<Long, Double>()
        var day = today
        val lastDay = subjects.maxOfOrNull(PlanSubject::examDate) ?: today
        while (day.isBefore(lastDay)) {
            if (day.dayOfWeek !in settings.restDays) {
                val eligible = subjects.filter { s ->
                    day.isBefore(s.examDate.minusDays(1)) && (remaining[s.id] ?: 0.0) > 0
                }
                val weights = eligible.associate { s ->
                    s.id to (s.difficulty.coerceAtLeast(1) * (remaining[s.id]
                        ?: 0.0) / daysLeft(s.examDate, day, settings.restDays).coerceAtLeast(1))
                }
                val totalWeight = weights.values.sum()
                var budget =
                    (settings.dailyStudyHours - existingTasks.filter { it.date == day && it.status == TaskStatus.RESCHEDULED }
                        .sumOf { it.hours }).coerceAtLeast(0.0)
                eligible.forEach { subject ->
                    if (totalWeight > 0 && budget >= .5) {
                        val proportional =
                            settings.dailyStudyHours * (weights[subject.id] ?: 0.0) / totalWeight
                        var share = minOf(budget, proportional)
                        val queue = cursors[subject.id] ?: mutableListOf()
                        while (share >= .5 && queue.isNotEmpty()) {
                            val topic = queue.first()
                            val alreadyAccounted =
                                existingTasks.filter { it.topicId == topic.id && (it.status == TaskStatus.DONE || (it.status == TaskStatus.RESCHEDULED && it.date >= today)) }
                                    .sumOf { it.hours }
                            val outstanding = cursorHours[topic.id]
                                ?: (topic.estimatedHours * speedRatio.coerceIn(
                                    .5,
                                    2.5
                                ) - alreadyAccounted).coerceAtLeast(0.0)
                            val slot = minOf(outstanding, share)
                            val rounded = (kotlin.math.floor(slot * 2) / 2).coerceAtLeast(.5)
                                .coerceAtMost(budget).coerceAtMost(share)
                            generated += PlanTask(id++, subject.id, topic.id, day, rounded)
                            budget -= rounded; share -= rounded; remaining[subject.id] =
                                ((remaining[subject.id] ?: 0.0) - rounded).coerceAtLeast(0.0)
                            val left = outstanding - rounded
                            if (left <= .001) {
                                queue.removeAt(0); cursorHours.remove(topic.id)
                            } else cursorHours[topic.id] = left
                        }
                    }
                }
            }
            day = day.plusDays(1)
        }
        return PlanResult(future + generated, warnings)
    }

    private fun daysLeft(examDate: LocalDate, day: LocalDate, restDays: Set<DayOfWeek>): Int =
        generateSequence(day) { it.plusDays(1) }
            .takeWhile { it.isBefore(examDate.minusDays(1)) }.count { it.dayOfWeek !in restDays }
}

object SpeedRatioCalculator {
    fun update(oldRatio: Double, actualHours: Double, estimatedHours: Double): Double {
        require(actualHours > 0 && estimatedHours > 0)
        val sample = (actualHours / estimatedHours).coerceIn(.5, 2.5)
        return .7 * oldRatio + .3 * sample
    }
}

object StudyStreakCalculator {
    fun streak(completedDays: Set<LocalDate>, today: LocalDate): Int {
        var date = if (today in completedDays) today else today.minusDays(1)
        var count = 0
        while (date in completedDays) {
            count++; date = date.minusDays(1)
        }
        return count
    }
}

object MissedTaskDetector {
    fun detect(tasks: List<PlanTask>, today: LocalDate): List<PlanTask> = tasks.map { task ->
        if (task.date < today && task.status in setOf(
                TaskStatus.PENDING,
                TaskStatus.RESCHEDULED
            )
        ) task.copy(status = TaskStatus.MISSED) else task
    }
}

object MissedTaskRescheduler {
    fun reschedule(
        task: PlanTask,
        today: LocalDate,
        eligibleDays: List<LocalDate>,
        dailyCapacity: Double,
        occupiedByDay: Map<LocalDate, Double>
    ): PlanTask? {
        if (task.status != TaskStatus.MISSED || dailyCapacity <= 0 || !dailyCapacity.isFinite()) return null
        val next = eligibleDays.asSequence().filter { it >= today }
            .firstOrNull { day -> (occupiedByDay[day] ?: 0.0) < dailyCapacity - 0.001 }
            ?: return null
        val free = (dailyCapacity - (occupiedByDay[next] ?: 0.0)).coerceAtLeast(0.0)
        return task.copy(
            date = next,
            hours = minOf(task.hours, free),
            status = TaskStatus.RESCHEDULED
        ).takeIf { it.hours > 0 }
    }
}
