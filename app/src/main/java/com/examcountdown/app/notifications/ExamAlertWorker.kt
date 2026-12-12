package com.examcountdown.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.examcountdown.app.ExamApplication
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class ExamAlertWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
      return try {
        val app = applicationContext as ExamApplication
        val repository = app.awaitRepository() ?: return Result.success()
        if (repository.preferences.accountKey != inputData.getString("account_key")) return Result.success()
        val data = repository.data.first(); if (!data.preferences.examAlerts) return Result.success()
        val examDay = inputData.getLong("exam_day", -1); val subjectId = inputData.getLong("subject_id", -1); val days = inputData.getInt("days_before", 1)
        val subject = data.subjects.firstOrNull { it.id == subjectId } ?: return Result.success()
        if (LocalDate.now().toEpochDay() != examDay - days) return Result.success()
        val topics = data.topics.filter { it.subjectId == subjectId }; val done = topics.count { it.isDone }; val percent = if (topics.isEmpty()) 0 else done * 100 / topics.size
        val arabic = data.preferences.language == "ar" || (data.preferences.language == "system" && java.util.Locale.getDefault().language == "ar")
        Notifications.post(applicationContext, if (arabic) { if (days == 1) "امتحان ${subject.name} غدًا" else "امتحان ${subject.name} بعد $days أيام" } else { if (days == 1) "${subject.name} exam tomorrow" else "${subject.name} exam in $days days" }, if (arabic) { if (days == 1) "حان وقت المراجعة النهائية." else "تم إنجاز $percent٪ من الموضوعات." } else { if (days == 1) "Time for final revision." else "$percent% of your topics are done." }, (subjectId * 10 + days).toInt())
        Result.success()
    } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
    catch (_: Exception) { if (runAttemptCount < 3) Result.retry() else Result.failure() }
    }
}
