package com.examcountdown.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.examcountdown.app.data.AppPreferences
import com.examcountdown.app.data.AuthResult
import com.examcountdown.app.data.AuthUser
import com.examcountdown.app.data.DashboardData
import com.examcountdown.app.data.PreferencesRules
import com.examcountdown.app.data.SummaryResult
import com.examcountdown.app.data.StudyTaskEntity
import com.examcountdown.app.data.TopicDraft
import com.examcountdown.app.data.TopicEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import java.time.LocalDate

data class ReplanUiState(
    val running: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

class ExamViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ExamApplication
    private var pendingRegistrationUser: AuthUser? = null
    val authentication = app.authentication
    val dashboard = app.repositoryState.flatMapLatest { repository ->
        repository?.data?.map { it as DashboardData? } ?: flowOf(null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val _replanState = MutableStateFlow(ReplanUiState())
    val replanState: StateFlow<ReplanUiState> = _replanState.asStateFlow()

    fun signIn(
        email: String,
        password: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit = {}
    ) = viewModelScope.launch {
        when (val result = app.authStore.signIn(email, password)) {
            is AuthResult.Failure -> onError(result.message)
            is AuthResult.Success -> {
                app.startSession(result.user); onSuccess()
            }
        }
    }

    fun register(
        name: String,
        email: String,
        password: String,
        confirmation: String,
        onError: (String) -> Unit,
        onRecoveryCode: (String) -> Unit
    ) = viewModelScope.launch {
        when (val result = app.authStore.register(name, email, password, confirmation)) {
            is AuthResult.Failure -> onError(result.message)
            is AuthResult.Success -> {
                pendingRegistrationUser = result.user
                onRecoveryCode(result.recoveryCode.orEmpty())
            }
        }
    }

    fun confirmRecoverySaved() = viewModelScope.launch {
        pendingRegistrationUser?.let { user ->
            pendingRegistrationUser = null; app.startSession(user)
        }
    }

    fun resetPassword(
        email: String,
        recoveryCode: String,
        password: String,
        confirmation: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) = viewModelScope.launch {
        when (val result =
            app.authStore.resetPassword(email, recoveryCode, password, confirmation)) {
            is AuthResult.Failure -> onError(result.message)
            is AuthResult.Success -> onSuccess()
        }
    }

    fun signOut() {
        pendingRegistrationUser = null; _replanState.value =
            ReplanUiState(); viewModelScope.launch { app.endSession() }
    }

    private fun repo() = app.repositoryState.value

    fun saveSubject(
        id: Long?,
        name: String,
        date: LocalDate,
        difficulty: Int,
        color: Int,
        topics: List<TopicDraft>,
        examTime: String? = null,
        classSchedule: String? = null,
        additionalInfo: String? = null,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {}
    ) {
        val repository = repo() ?: return onError("Sign in before saving subject data.")
        viewModelScope.launch {
            runCatching {
                repository.saveSubject(
                    id,
                    name,
                    date,
                    difficulty,
                    color,
                    topics,
                    examTime,
                    classSchedule,
                    additionalInfo
                )
            }.onSuccess { onSuccess() }
                .onFailure { onError(it.message ?: "Could not save subject") }
        }
    }

    fun deleteSubject(id: Long) {
        val repository = repo() ?: return; viewModelScope.launch { repository.deleteSubject(id) }
    }

    fun setDone(task: StudyTaskEntity, actual: Double?) {
        val repository = repo() ?: return; viewModelScope.launch {
            repository.setTaskDone(
                task,
                actual
            )
        }
    }

    fun replan() {
        val repository = repo() ?: run {
            _replanState.value = ReplanUiState(error = "Sign in before replanning."); return
        }
        viewModelScope.launch {
            _replanState.value = ReplanUiState(running = true)
            runCatching { repository.replan() }
                .onSuccess { result ->
                    _replanState.value = ReplanUiState(message = result.message)
                }
                .onFailure { error ->
                    _replanState.value =
                        ReplanUiState(error = error.message ?: "Could not update the plan.")
                }
        }
    }

    fun clearReplanMessage() {
        _replanState.value = ReplanUiState()
    }

    fun saveSettings(transform: (AppPreferences) -> AppPreferences) {
        val repository = repo() ?: return
        viewModelScope.launch {
            val before = repository.preferences.values.first()
            repository.preferences.update(transform)
            val after = repository.preferences.values.first()
            if (PreferencesRules.isThemeOnlyChange(before, after)) return@launch
            repository.preferences.applicationContext.getSharedPreferences(
                "exam_countdown_settings",
                android.content.Context.MODE_PRIVATE
            ).edit().putString("ui_language", after.language).apply()
            com.examcountdown.app.notifications.Notifications.createChannel(repository.preferences.applicationContext)
            if (before.dailyHours != after.dailyHours || before.restDays != after.restDays || before.speedRatio != after.speedRatio) repository.replan()
            runCatching { com.examcountdown.app.widget.ExamCountdownWidget.update(repository.preferences.applicationContext) }
            if (before.dailyReminderEnabled != after.dailyReminderEnabled || before.reminderMinutes != after.reminderMinutes || before.onboardingComplete != after.onboardingComplete) {
                if (after.dailyReminderEnabled && after.onboardingComplete) com.examcountdown.app.notifications.Notifications.scheduleDaily(
                    repository.preferences.applicationContext,
                    after.reminderMinutes,
                    repository.preferences.accountKey
                )
                else com.examcountdown.app.notifications.Notifications.cancelDaily(repository.preferences.applicationContext)
            }
            if (before.examAlerts != after.examAlerts) {
                val subjects = repository.data.first().subjects
                subjects.forEach { subject ->
                    if (after.examAlerts) repository.refreshExamAlerts(
                        subject.id,
                        LocalDate.ofEpochDay(subject.examEpochDay)
                    ) else repository.cancelExamAlertsFor(subject.id)
                }
            }
        }
    }

    fun saveTopic(topic: TopicEntity) {
        val repository = repo() ?: return; viewModelScope.launch { repository.saveTopic(topic) }
    }

    fun deleteTopic(topic: TopicEntity) {
        val repository = repo() ?: return; viewModelScope.launch { repository.deleteTopic(topic) }
    }

    fun rescheduleMissed(taskId: Long, onResult: (Boolean) -> Unit = {}) {
        val repository = repo() ?: return onResult(false); viewModelScope.launch {
            val result =
                runCatching { repository.rescheduleMissedTask(taskId) }.getOrDefault(false); runCatching {
            com.examcountdown.app.widget.ExamCountdownWidget.update(
                repository.preferences.applicationContext
            )
        }; onResult(result)
        }
    }

    fun importSchedules(
        rows: List<com.examcountdown.app.domain.ParsedScheduleSubject>,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        val repository = repo() ?: return onError("Sign in before importing data.")
        viewModelScope.launch {
            runCatching { repository.importSchedules(rows) }.onSuccess { onSuccess() }
                .onFailure { onError(it.message ?: "Could not import schedule") }
        }
    }

    suspend fun summarize(text: String): SummaryResult =
        com.examcountdown.app.data.SecureSummaryService(BuildConfig.AI_SUMMARY_ENDPOINT)
            .summarize(text)

    suspend fun analyzeSchedule(
        uri: android.net.Uri,
        fileName: String,
        mimeType: String
    ): List<com.examcountdown.app.domain.ParsedScheduleSubject> =
        com.examcountdown.app.data.StudyMaterialAnalysisService(BuildConfig.AI_ANALYSIS_ENDPOINT)
            .analyze(app.contentResolver, uri, fileName, mimeType)

    fun requestSummary(topicId: Long, text: String, onResult: (Result<SummaryResult>) -> Unit) {
        val repository = repo()
            ?: return onResult(Result.failure(IllegalStateException("Sign in before requesting a summary.")))
        viewModelScope.launch {
            val result = runCatching {
                summarize(text).also { summary ->
                    repository.saveSummary(topicId, summary.summary, summary.questions)
                }
            }
            onResult(result)
        }
    }
}
