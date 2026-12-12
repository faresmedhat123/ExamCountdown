package com.examcountdown.app.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.*
import androidx.glance.appwidget.*
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.currentState
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.layout.*
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.work.*
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import com.examcountdown.app.ExamApplication
import com.examcountdown.app.MainActivity
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class ExamCountdownWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { Content() }
    }

    @Composable
    private fun Content() {
        val pending = currentState<Preferences>()
        Column(
            GlanceModifier.fillMaxSize()
                .background(ColorProvider(android.graphics.Color.rgb(91, 91, 214)))
                .clickable(actionStartActivity<MainActivity>()).padding(12.dp),
            verticalAlignment = androidx.glance.layout.Alignment.Vertical.CenterVertically
        ) {
            val arabic = pending[WIDGET_ARABIC] == "true"
            Text(
                if (arabic) "الامتحان القادم" else "Next exam",
                style = TextStyle(color = ColorProvider(android.graphics.Color.WHITE))
            )
            Text(
                pending[WIDGET_SUBJECT] ?: if (arabic) "أضف مادة" else "Add a subject",
                style = TextStyle(color = ColorProvider(android.graphics.Color.WHITE))
            )
            Text(pending[WIDGET_DAYS]?.let { if (arabic) "$it يومًا" else "$it days" } ?: "—",
                style = TextStyle(color = ColorProvider(android.graphics.Color.rgb(255, 210, 210))))
            Text(
                pending[WIDGET_PROGRESS]
                    ?: if (arabic) "اليوم: ٠ مهام · ٠٫٠ س" else "Today: 0 tasks · 0.0 h",
                style = TextStyle(color = ColorProvider(android.graphics.Color.WHITE))
            )
            Text(
                if (arabic) "اضغط لفتح التطبيق" else "Tap to open the app",
                style = TextStyle(color = ColorProvider(android.graphics.Color.WHITE))
            )
        }
    }

    companion object {
        val WIDGET_SUBJECT = stringPreferencesKey("subject")
        val WIDGET_DAYS = stringPreferencesKey("days")
        val WIDGET_PROGRESS = stringPreferencesKey("progress")
        val WIDGET_ARABIC = stringPreferencesKey("arabic")
        suspend fun update(context: Context) {
            val app = context.applicationContext as ExamApplication
            val repository = app.awaitRepository()
            if (repository == null) {
                clear(context); return
            }
            val d = repository.data.first();
            val next = d.subjects.filter { it.examEpochDay >= LocalDate.now().toEpochDay() }
                .minByOrNull { it.examEpochDay }
            val arabic =
                d.preferences.language == "ar" || (d.preferences.language == "system" && java.util.Locale.getDefault().language == "ar")
            val today = LocalDate.now().toEpochDay();
            val tasks = d.tasks.filter { it.dateEpochDay == today };
            val done = tasks.count { it.status == "DONE" };
            val hours = "%.1f".format(tasks.filter { it.status == "DONE" }
                .sumOf { it.actualHours ?: it.plannedHours })
            val prefs = mutablePreferencesOf(
                WIDGET_ARABIC to arabic.toString(),
                WIDGET_SUBJECT to (next?.name ?: if (arabic) "أضف مادة" else "Add a subject"),
                WIDGET_DAYS to (next?.let { (it.examEpochDay - today).toString() } ?: "—"),
                WIDGET_PROGRESS to if (arabic) "اليوم: $done من ${tasks.size} مهام · $hours س" else "Today: $done of ${tasks.size} tasks · $hours h"
            )
            val widget = ExamCountdownWidget()
            runCatching {
                val manager = GlanceAppWidgetManager(context)
                manager.getGlanceIds(ExamCountdownWidget::class.java).forEach { glanceId ->
                    updateAppWidgetState(context, glanceId) { prefs }
                    widget.update(context, glanceId)
                }
            }
        }

        suspend fun clear(context: Context) {
            val prefs = mutablePreferencesOf(
                WIDGET_ARABIC to "false",
                WIDGET_SUBJECT to "Sign in to ExamCountdown",
                WIDGET_DAYS to "—",
                WIDGET_PROGRESS to ""
            )
            val widget = ExamCountdownWidget()
            runCatching {
                val manager = GlanceAppWidgetManager(context)
                manager.getGlanceIds(ExamCountdownWidget::class.java).forEach { glanceId ->
                    updateAppWidgetState(context, glanceId) { prefs }
                    widget.update(context, glanceId)
                }
            }
        }
    }
}

class ExamWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ExamCountdownWidget()
}

class WidgetRefreshWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        runCatching { ExamCountdownWidget.update(applicationContext); Result.success() }.getOrElse { if (runAttemptCount < 3) Result.retry() else Result.failure() }

    companion object {
        fun schedule(context: Context) {
            val work = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(
                24,
                TimeUnit.HOURS
            ).build(); runCatching {
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    "widget_refresh",
                    ExistingPeriodicWorkPolicy.UPDATE,
                    work
                )
            }
        }
    }
}
