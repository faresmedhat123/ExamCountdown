package com.examcountdown.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import androidx.glance.appwidget.updateAll
import com.examcountdown.app.widget.ExamCountdownWidget
import com.examcountdown.app.ExamApplication
import com.examcountdown.app.MainActivity
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object Notifications {
    const val CHANNEL = "exam_study_reminders"
    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val language =
                context.getSharedPreferences("exam_countdown_settings", Context.MODE_PRIVATE)
                    .getString("ui_language", "system")
            val arabic =
                language == "ar" || (language == "system" && java.util.Locale.getDefault().language == "ar")
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    CHANNEL,
                    if (arabic) "تذكيرات الدراسة" else "Study reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description =
                        if (arabic) "مهام الدراسة اليومية والامتحانات القادمة" else "Daily study tasks and upcoming examinations"
                })
        }
    }

    fun post(context: Context, title: String, body: String, id: Int) {
        createChannel(context)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return
        NotificationManagerCompat.from(context).notify(
            id,
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title)
                .setContentText(body).setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(
                    PendingIntent.getActivity(
                        context,
                        id,
                        Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                ).setAutoCancel(true).build()
        )
    }

    fun scheduleDaily(context: Context, minuteOfDay: Int, accountKey: String): Boolean {
        return enqueueDaily(context, minuteOfDay, accountKey, ExistingWorkPolicy.REPLACE)
    }

    fun scheduleNextDaily(context: Context, minuteOfDay: Int, accountKey: String): Boolean =
        enqueueDaily(context, minuteOfDay, accountKey, ExistingWorkPolicy.APPEND_OR_REPLACE)

    private fun enqueueDaily(
        context: Context,
        minuteOfDay: Int,
        accountKey: String,
        policy: ExistingWorkPolicy
    ): Boolean {
        val now = LocalDateTime.now();
        val next = ReminderSchedule.nextOccurrence(now, minuteOfDay)
        val delay = Duration.between(now, next).toMillis().coerceAtLeast(0L)
        val work = OneTimeWorkRequestBuilder<DailyReminderWorker>().setInitialDelay(
            delay,
            TimeUnit.MILLISECONDS
        ).setInputData(workDataOf("account_key" to accountKey)).build()
        return runCatching {
            WorkManager.getInstance(context)
                .enqueueUniqueWork("daily_study_reminder", policy, work); true
        }.getOrDefault(false)
    }

    fun cancelDaily(context: Context): Boolean = runCatching {
        WorkManager.getInstance(context).cancelUniqueWork("daily_study_reminder"); true
    }.getOrDefault(false)

    fun scheduleMorningCheck(context: Context) {
        val now = LocalDateTime.now();
        var next = now.toLocalDate().atTime(7, 0); if (!next.isAfter(now)) next = next.plusDays(1)
        val work = PeriodicWorkRequestBuilder<MissedTaskWorker>(24, TimeUnit.HOURS).setInitialDelay(
            Duration.between(now, next).toMillis(),
            TimeUnit.MILLISECONDS
        ).build()
        runCatching {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "missed_task_detection",
                ExistingPeriodicWorkPolicy.UPDATE,
                work
            )
        }
    }
}

class DailyReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            val repo =
                (applicationContext as ExamApplication).awaitRepository() ?: return Result.success()
            if (repo.preferences.accountKey != inputData.getString("account_key")) return Result.success()
            val prefs = repo.preferences.values.first()
            if (!prefs.onboardingComplete || !prefs.dailyReminderEnabled) {
                Notifications.cancelDaily(applicationContext); return Result.success()
            }
            val today = java.time.LocalDate.now().toEpochDay()
            val d = repo.data.first();
            val tasks = d.tasks.filter {
                it.dateEpochDay == today && it.status in setOf(
                    "PENDING",
                    "RESCHEDULED"
                )
            };
            val names =
                tasks.mapNotNull { t -> d.topics.firstOrNull { it.id == t.topicId }?.title }.take(3)
                    .joinToString(", ")
            val arabic =
                d.preferences.language == "ar" || (d.preferences.language == "system" && java.util.Locale.getDefault().language == "ar")
            if (tasks.isNotEmpty()) {
                Notifications.post(
                    applicationContext,
                    if (arabic) "مهام اليوم: ${tasks.size} · ${d.preferences.dailyHours} ساعة" else "Today: ${tasks.size} tasks, ${d.preferences.dailyHours} hours",
                    names.ifBlank { if (arabic) "خطة الدراسة جاهزة." else "Your study plan is ready." },
                    300
                )
                ExamCountdownWidget.update(applicationContext)
            }
            Notifications.scheduleNextDaily(
                applicationContext,
                prefs.reminderMinutes,
                repo.preferences.accountKey
            )
            Result.success()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}

class MissedTaskWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val app = applicationContext as ExamApplication;
        val repo = app.awaitRepository() ?: return Result.success();
        val count = repo.detectMissed()
        if (count > 0) {
            val prefs = repo.preferences.values.first();
            val arabic =
                prefs.language == "ar" || (prefs.language == "system" && java.util.Locale.getDefault().language == "ar"); Notifications.post(
                applicationContext,
                if (arabic) "تم تحديث خطتك" else "Your plan was adjusted",
                if (arabic) "تم وضع $count من المهام الفائتة في الأيام التالية." else "$count missed tasks were moved to the next days.",
                301
            ); ExamCountdownWidget.update(applicationContext)
        }
        Result.success()
    } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        if (runAttemptCount < 3) Result.retry() else Result.failure()
    }
}
