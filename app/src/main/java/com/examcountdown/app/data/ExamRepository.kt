package com.examcountdown.app.data

import androidx.room.withTransaction
import com.examcountdown.app.domain.*
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import androidx.work.*
import com.examcountdown.app.notifications.ExamAlertWorker
import java.util.concurrent.TimeUnit
import com.examcountdown.app.notifications.Notifications
import com.examcountdown.app.widget.ExamCountdownWidget
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

data class DashboardData(
    val subjects: List<SubjectEntity>,
    val topics: List<TopicEntity>,
    val tasks: List<StudyTaskEntity>,
    val preferences: AppPreferences,
    val lectureSlots: List<LectureSlotEntity> = emptyList()
)

data class TopicDraft(val id: Long?, val title: String, val estimatedHours: Double)
data class ReplanResult(val message: String, val changedTasks: Int, val scheduledTasks: Int)

class ExamRepository(private val db: ExamDatabase, val preferences: PreferencesStore) {
    val data = combine(
        db.subjects().observeAll(),
        db.topics().observeAll(),
        db.tasks().observeAll(),
        preferences.values,
        db.lectureSlots().observeAll()
    ) { subjects, topics, tasks, prefs, slots ->
        DashboardData(
            subjects,
            topics,
            tasks,
            prefs,
            slots
        )
    }

    suspend fun saveSubject(
        subjectId: Long?,
        name: String,
        exam: LocalDate,
        difficulty: Int,
        color: Int,
        topicRows: List<TopicDraft>,
        examTime: String? = null,
        classSchedule: String? = null,
        additionalInfo: String? = null
    ) {
        require(name.isNotBlank()); require(exam.isAfter(LocalDate.now())); require(difficulty in 1..5); require(
            topicRows.isNotEmpty() && topicRows.all { it.title.isNotBlank() && it.estimatedHours > 0 && it.estimatedHours.isFinite() })
        var savedId = subjectId ?: 0L
        db.withTransaction {
            val id = if (subjectId == null) db.subjects().insert(
                SubjectEntity(
                    name = name.trim(),
                    examEpochDay = exam.toEpochDay(),
                    difficulty = difficulty,
                    colorArgb = color,
                    examTime = examTime?.trim()?.takeIf(String::isNotBlank),
                    classSchedule = classSchedule?.trim()?.takeIf(String::isNotBlank),
                    additionalInfo = additionalInfo?.trim()?.takeIf(String::isNotBlank)
                )
            ) else {
                val old = db.subjects().get(subjectId) ?: error("Subject no longer exists")
                db.subjects().update(
                    old.copy(
                        name = name.trim(),
                        examEpochDay = exam.toEpochDay(),
                        difficulty = difficulty,
                        colorArgb = color,
                        examTime = examTime?.trim()?.takeIf(String::isNotBlank),
                        classSchedule = classSchedule?.trim()?.takeIf(String::isNotBlank),
                        additionalInfo = additionalInfo?.trim()?.takeIf(String::isNotBlank)
                    )
                ); subjectId
            }
            val existing = if (subjectId != null) db.topics().forSubject(id) else emptyList()
            val existingById = existing.associateBy { it.id }
            val requestedIds = topicRows.mapNotNull { it.id }
            require(requestedIds.distinct().size == requestedIds.size) { "A topic was included more than once" }
            require(requestedIds.all { it in existingById }) { "A topic no longer belongs to this subject" }
            topicRows.forEachIndexed { index, row ->
                val old = row.id?.let(existingById::get)
                if (old == null) db.topics().insert(
                    TopicEntity(
                        subjectId = id,
                        title = row.title.trim(),
                        estimatedHours = row.estimatedHours,
                        orderIndex = index
                    )
                )
                else db.topics().update(
                    old.copy(
                        title = row.title.trim(),
                        estimatedHours = row.estimatedHours,
                        orderIndex = index
                    )
                )
            }
            existing.filter { it.id !in requestedIds }.forEach { db.topics().delete(it) }
            replanLocked(LocalDate.now())
            savedId = id
        }
        val alertPrefs = preferences.values.first().examAlerts
        if (alertPrefs) scheduleExamAlerts(savedId, exam) else cancelExamAlerts(savedId)
        scheduleDailyReminder()
        runCatching { ExamCountdownWidget.update(preferences.applicationContext) }
    }

    suspend fun importSchedules(rows: List<ParsedScheduleSubject>) {
        require(rows.isNotEmpty()) { "No valid entries to import" }
        require(rows.all {
            it.name.isNotBlank() && it.examDate.isAfter(LocalDate.now()) && it.topics.isNotEmpty() && it.topics.all { topic -> topic.first.isNotBlank() && topic.second > 0 && topic.second.isFinite() } && it.lectureSlots.all(
                LectureSlotRules::isValid
            )
        }) { "Schedule contains invalid subjects, dates, topics, or class time slots" }
        val normalizedKeys = rows.map { it.name.trim().lowercase() to it.examDate.toEpochDay() }
        require(normalizedKeys.distinct().size == normalizedKeys.size) { "The schedule contains duplicate subjects" }
        val saved = db.withTransaction {
            val existingKeys =
                db.subjects().getAll().map { it.name.trim().lowercase() to it.examEpochDay }.toSet()
            require(normalizedKeys.none { it in existingKeys }) { "A subject with the same name and exam date already exists" }
            val result = rows.map { row ->
                val subjectId = db.subjects().insert(
                    SubjectEntity(
                        name = row.name.trim(),
                        examEpochDay = row.examDate.toEpochDay(),
                        difficulty = 3,
                        colorArgb = 0xFF5B5BD6.toInt(),
                        examTime = row.examTime,
                        classSchedule = row.classSchedule,
                        additionalInfo = row.additionalInfo
                    )
                )
                row.topics.forEachIndexed { index, topic ->
                    db.topics().insert(
                        TopicEntity(
                            subjectId = subjectId,
                            title = topic.first.trim(),
                            estimatedHours = topic.second,
                            orderIndex = index
                        )
                    )
                }
                row.lectureSlots.forEach { slot ->
                    db.lectureSlots().insert(
                        LectureSlotEntity(
                            subjectId = subjectId,
                            dayOfWeek = slot.dayOfWeek,
                            startMinute = slot.startMinute,
                            endMinute = slot.endMinute,
                            title = slot.title.trim()
                        )
                    )
                }
                subjectId to row.examDate
            }
            replanLocked(LocalDate.now())
            result
        }
        if (preferences.values.first().examAlerts) saved.forEach { (id, date) ->
            scheduleExamAlerts(
                id,
                date
            )
        }
        scheduleDailyReminder()
        runCatching { ExamCountdownWidget.update(preferences.applicationContext) }
    }

    suspend fun deleteSubject(id: Long) {
        db.withTransaction {
            db.subjects().get(id)?.let { db.subjects().delete(it) }; replanLocked(
            LocalDate.now()
        )
        }; cancelExamAlerts(id); runCatching { ExamCountdownWidget.update(preferences.applicationContext) }
    }

    suspend fun saveTopic(topic: TopicEntity) {
        db.withTransaction {
            if (topic.id == 0L) db.topics().insert(topic) else db.topics()
                .update(topic); replanLocked(LocalDate.now())
        }; runCatching { ExamCountdownWidget.update(preferences.applicationContext) }
    }

    suspend fun deleteTopic(topic: TopicEntity) {
        db.withTransaction {
            db.topics().delete(topic); replanLocked(LocalDate.now())
        }; runCatching { ExamCountdownWidget.update(preferences.applicationContext) }
    }

    suspend fun saveSummary(topicId: Long, summary: String, questions: List<String>) {
        val topic = db.topics().get(topicId) ?: error("Topic no longer exists")
        db.topics().update(
            topic.copy(
                aiSummary = summary,
                aiQuestions = questions.joinToString("\n"),
                summaryUpdatedAt = System.currentTimeMillis()
            )
        )
        val cacheName =
            if (preferences.accountKey == "primary") "ai_cache" else "ai_cache_${preferences.accountKey}"
        preferences.applicationContext.getSharedPreferences(
            cacheName,
            android.content.Context.MODE_PRIVATE
        ).edit().putString("summary", summary).putString("questions", questions.joinToString("\n"))
            .putString("topic", topic.title).apply()
    }

    suspend fun setTaskDone(task: StudyTaskEntity, actualHours: Double?) {
        val actual = actualHours?.takeIf { it > 0 } ?: task.plannedHours
        db.withTransaction {
            val currentTask = db.tasks().get(task.id) ?: return@withTransaction
            if (currentTask.status !in setOf("PENDING", "RESCHEDULED")) return@withTransaction
            db.tasks().update(
                currentTask.copy(
                    status = "DONE",
                    actualHours = actual,
                    completedAt = System.currentTimeMillis()
                )
            )
            val topic = db.topics().get(task.topicId)
            if (topic != null) {
                if (actualHours != null && !topic.isDone) {
                    val current = preferences.values.first()
                    preferences.update {
                        it.copy(
                            speedRatio = SpeedRatioCalculator.update(
                                current.speedRatio,
                                actual,
                                topic.estimatedHours
                            )
                        )
                    }
                }
                if ((actual >= topic.estimatedHours || actualHours == null) && !topic.isDone) db.topics()
                    .update(topic.copy(isDone = true, actualHours = actual))
            }
            replanLocked(LocalDate.now())
        }
        runCatching { ExamCountdownWidget.update(preferences.applicationContext) }
    }

    suspend fun replan(today: LocalDate = LocalDate.now()): ReplanResult {
        val result = db.withTransaction {
            val subjects = db.subjects().getAll()
            val topics = db.topics().getAll()
            if (subjects.isEmpty()) return@withTransaction ReplanResult(
                "Add a subject and exam date before replanning.",
                0,
                0
            )
            val activeSubjectIds =
                subjects.filter { LocalDate.ofEpochDay(it.examEpochDay).isAfter(today) }
                    .map { it.id }.toSet()
            if (topics.none { !it.isDone && it.subjectId in activeSubjectIds && it.estimatedHours > 0 }) {
                return@withTransaction ReplanResult(
                    "Add an unfinished topic with an upcoming exam to build a study plan.",
                    0,
                    0
                )
            }
            val before = db.tasks().getAll().filter {
                it.dateEpochDay >= today.toEpochDay() && it.status in setOf(
                    "PENDING",
                    "RESCHEDULED"
                )
            }
                .associateBy { "${it.topicId}:${it.dateEpochDay}" }
            replanLocked(today)
            val after = db.tasks().getAll().filter {
                it.dateEpochDay >= today.toEpochDay() && it.status in setOf(
                    "PENDING",
                    "RESCHEDULED"
                )
            }
            val afterByKey = after.associateBy { "${it.topicId}:${it.dateEpochDay}" }
            val changed =
                (before.keys + afterByKey.keys).count { key -> before[key]?.plannedHours != afterByKey[key]?.plannedHours }
            val message = when {
                after.isEmpty() -> "The plan was checked, but no study time is available before the upcoming exams. Adjust daily hours or rest days."
                changed == 0 -> "Your current plan is already suitable. All ${after.size} upcoming sessions remain scheduled within your available study hours."
                else -> "Plan updated: ${after.size} upcoming sessions scheduled; $changed sessions changed."
            }
            ReplanResult(message, changed, after.size)
        }
        runCatching { ExamCountdownWidget.update(preferences.applicationContext) }
        return result
    }

    suspend fun detectMissed(today: LocalDate = LocalDate.now()): Int {
        val missed = db.tasks().markPastPendingMissed(today.toEpochDay())
        if (missed > 0) replan(today)
        return missed
    }

    suspend fun rescheduleMissedTask(taskId: Long, today: LocalDate = LocalDate.now()): Boolean =
        db.withTransaction {
            val task = db.tasks().get(taskId) ?: return@withTransaction false
            if (task.status != "MISSED") return@withTransaction false
            val prefs = preferences.values.first()
            val subjects = db.subjects().getAll()
            val topics = db.topics().getAll()
            val tasks = db.tasks().getAll()
            val subject =
                subjects.firstOrNull { it.id == task.subjectId } ?: return@withTransaction false
            val eligible = generateSequence(today) { it.plusDays(1) }.takeWhile {
                it.isBefore(
                    LocalDate.ofEpochDay(subject.examEpochDay).minusDays(1)
                )
            }.filter { date ->
                val dow =
                    if (date.dayOfWeek.value == 7) 0 else date.dayOfWeek.value; dow !in prefs.restDays
            }.take(365).toList()
            val occupied = tasks.filter {
                it.dateEpochDay >= today.toEpochDay() && it.status in setOf(
                    "PENDING",
                    "RESCHEDULED"
                )
            }.groupBy { LocalDate.ofEpochDay(it.dateEpochDay) }
                .mapValues { (_, list) -> list.sumOf { it.plannedHours } }
            val moved = com.examcountdown.app.domain.MissedTaskRescheduler.reschedule(
                com.examcountdown.app.domain.PlanTask(
                    task.id,
                    task.subjectId,
                    task.topicId,
                    LocalDate.ofEpochDay(task.dateEpochDay),
                    task.plannedHours,
                    TaskStatus.MISSED
                ), today, eligible, prefs.dailyHours, occupied
            ) ?: return@withTransaction false
            db.tasks().update(
                task.copy(
                    dateEpochDay = moved.date.toEpochDay(),
                    plannedHours = moved.hours,
                    status = "RESCHEDULED"
                )
            )
            replanLocked(today)
            true
        }

    private suspend fun scheduleExamAlerts(subjectId: Long, exam: LocalDate) {
        val context = preferences.applicationContext
        cancelExamAlerts(subjectId)
        for (days in listOf(3, 1)) {
            val runDate = exam.minusDays(days.toLong())
            if (!runDate.isAfter(LocalDate.now())) continue
            val delay =
                java.time.Duration.between(LocalDateTime.now(), runDate.atTime(9, 0)).toMillis()
                    .coerceAtLeast(0)
            val request = OneTimeWorkRequestBuilder<ExamAlertWorker>().setInitialDelay(
                delay,
                TimeUnit.MILLISECONDS
            ).setInputData(
                workDataOf(
                    "exam_day" to exam.toEpochDay(),
                    "subject_id" to subjectId,
                    "days_before" to days,
                    "account_key" to preferences.accountKey
                )
            ).build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "exam_alert_${preferences.accountKey}_${subjectId}_$days",
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }

    private fun cancelExamAlerts(subjectId: Long) {
        listOf(3, 1).forEach {
            WorkManager.getInstance(preferences.applicationContext)
                .cancelUniqueWork("exam_alert_${preferences.accountKey}_${subjectId}_$it")
        }
    }

    suspend fun refreshExamAlerts(subjectId: Long, exam: LocalDate) {
        if (preferences.values.first().examAlerts) scheduleExamAlerts(subjectId, exam)
    }

    fun cancelExamAlertsFor(subjectId: Long) = cancelExamAlerts(subjectId)
    private suspend fun scheduleDailyReminder() {
        val prefs = preferences.values.first()
        if (prefs.dailyReminderEnabled && prefs.onboardingComplete) Notifications.scheduleDaily(
            preferences.applicationContext,
            prefs.reminderMinutes,
            preferences.accountKey
        )
        else Notifications.cancelDaily(preferences.applicationContext)
    }

    private suspend fun replanLocked(today: LocalDate) {
        db.tasks().markPastPendingMissed(today.toEpochDay())
        val subjects = db.subjects().getAll()
        val topics = db.topics().getAll()
        val tasks = db.tasks().getAll().map {
            PlanTask(
                it.id,
                it.subjectId,
                it.topicId,
                LocalDate.ofEpochDay(it.dateEpochDay),
                it.plannedHours,
                runCatching { TaskStatus.valueOf(it.status) }.getOrDefault(TaskStatus.PENDING)
            )
        }
        val prefs = preferences.values.first()
        db.tasks().deleteFuturePending(today.toEpochDay())
        val result = PlanningEngine.generatePlan(
            subjects.map {
                PlanSubject(
                    it.id,
                    it.name,
                    LocalDate.ofEpochDay(it.examEpochDay),
                    it.difficulty
                )
            },
            topics.map {
                PlanTopic(
                    it.id,
                    it.subjectId,
                    it.title,
                    it.estimatedHours,
                    it.orderIndex,
                    it.isDone
                )
            },
            tasks,
            PlannerSettings(
                prefs.dailyHours,
                prefs.restDays.mapNotNull { runCatching { DayOfWeek.of(if (it == 0) 7 else it) }.getOrNull() }
                    .toSet()
            ),
            prefs.speedRatio,
            today
        )
        val adds = result.tasks.filter { it.id == 0L || tasks.none { old -> old.id == it.id } }
            .map {
                StudyTaskEntity(
                    subjectId = it.subjectId,
                    topicId = it.topicId,
                    dateEpochDay = it.date.toEpochDay(),
                    plannedHours = it.hours,
                    status = "PENDING"
                )
            }
        if (adds.isNotEmpty()) db.tasks().insertAll(adds)
    }
}
