package com.examcountdown.app

import android.app.Application
import androidx.room.Room
import androidx.work.Configuration
import androidx.core.app.NotificationManagerCompat
import com.examcountdown.app.data.AuthStore
import com.examcountdown.app.data.AuthUser
import com.examcountdown.app.data.ExamDatabase
import com.examcountdown.app.data.ExamRepository
import com.examcountdown.app.data.PreferencesStore
import com.examcountdown.app.notifications.Notifications
import com.examcountdown.app.widget.ExamCountdownWidget
import com.examcountdown.app.widget.WidgetRefreshWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AuthenticationState {
    data object Loading : AuthenticationState
    data object SignedOut : AuthenticationState
    data class SignedIn(val user: AuthUser) : AuthenticationState
}

class ExamApplication : Application(), Configuration.Provider {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val authStore by lazy { AuthStore(this) }
    private val _authentication = MutableStateFlow<AuthenticationState>(AuthenticationState.Loading)
    val authentication: StateFlow<AuthenticationState> = _authentication.asStateFlow()
    private val _repository = MutableStateFlow<ExamRepository?>(null)
    val repositoryState: StateFlow<ExamRepository?> = _repository.asStateFlow()
    val repository: ExamRepository get() = checkNotNull(_repository.value) { "No user is signed in" }
    private val databases = mutableMapOf<String, ExamDatabase>()
    private val repositories = mutableMapOf<String, ExamRepository>()

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setMinimumLoggingLevel(android.util.Log.INFO).build()

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannel(this)
        Notifications.scheduleMorningCheck(this)
        WidgetRefreshWorker.schedule(this)
        appScope.launch {
            val user = runCatching { authStore.restoreSession() }.getOrNull()
            if (user == null) _authentication.value = AuthenticationState.SignedOut else activate(
                user
            )
        }
    }

    suspend fun startSession(user: AuthUser) {
        authStore.saveSession(user.email)
        activate(user)
    }

    suspend fun endSession() {
        authStore.clearSession()
        val old = _repository.value
        old?.data?.let {
            runCatching {
                it.first().subjects.forEach { subject ->
                    old.cancelExamAlertsFor(
                        subject.id
                    )
                }
            }
        }
        Notifications.cancelDaily(this)
        NotificationManagerCompat.from(this).cancelAll()
        old?.preferences?.accountKey?.let { key ->
            val prefsName =
                if (key == "primary") "exam_countdown_import" else "exam_countdown_import_$key"
            getSharedPreferences(prefsName, MODE_PRIVATE).edit().clear().apply()
            getSharedPreferences(
                if (key == "primary") "ai_cache" else "ai_cache_$key",
                MODE_PRIVATE
            ).edit().clear().apply()
        }
        _repository.value = null
        _authentication.value = AuthenticationState.SignedOut
        runCatching { ExamCountdownWidget.clear(this) }
    }

    suspend fun awaitRepository(): ExamRepository? {
        authentication.first { it !is AuthenticationState.Loading }
        return _repository.value
    }

    private suspend fun activate(user: AuthUser) {
        withContext(Dispatchers.IO) {
            if (_authentication.value is AuthenticationState.SignedIn && (_authentication.value as AuthenticationState.SignedIn).user.storageKey == user.storageKey) return@withContext
            val dbName =
                if (user.storageKey == "primary") "exam_countdown.db" else "exam_countdown_${user.storageKey}.db"
            val repo = repositories.getOrPut(user.storageKey) {
                val db = databases.getOrPut(user.storageKey) {
                    Room.databaseBuilder(this@ExamApplication, ExamDatabase::class.java, dbName)
                        .addMigrations(ExamDatabase.MIGRATION_1_2, ExamDatabase.MIGRATION_2_3)
                        .build()
                }
                ExamRepository(db, PreferencesStore(this@ExamApplication, user.storageKey))
            }
            _repository.value = repo
            _authentication.value = AuthenticationState.SignedIn(user)
            runCatching {
                val prefs = repo.preferences.values.first()
                getSharedPreferences("exam_countdown_settings", MODE_PRIVATE).edit()
                    .putString("ui_language", prefs.language).apply()
                Notifications.createChannel(this@ExamApplication)
                if (prefs.dailyReminderEnabled && prefs.onboardingComplete) Notifications.scheduleDaily(
                    this@ExamApplication,
                    prefs.reminderMinutes,
                    repo.preferences.accountKey
                )
                else Notifications.cancelDaily(this@ExamApplication)
                if (prefs.examAlerts) repo.data.first().subjects.forEach { subject ->
                    repo.refreshExamAlerts(
                        subject.id,
                        java.time.LocalDate.ofEpochDay(subject.examEpochDay)
                    )
                }
                ExamCountdownWidget.update(this@ExamApplication)
            }
        }
    }
}
