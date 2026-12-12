package com.examcountdown.app.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AppPreferences(
    val dailyHours: Double = 5.0,
    val restDays: Set<Int> = setOf(5),
    val reminderMinutes: Int = 1200,
    val examAlerts: Boolean = true,
    val language: String = "system",
    val theme: String = "SYSTEM",
    val speedRatio: Double = 1.0,
    val onboardingComplete: Boolean = false,
    val dailyReminderEnabled: Boolean = true
)

object PreferencesRules {
    fun isThemeOnlyChange(before: AppPreferences, after: AppPreferences): Boolean =
        before.theme != after.theme && before.copy(theme = after.theme) == after

    fun normalize(value: AppPreferences): AppPreferences = value.copy(
        dailyHours = value.dailyHours.takeIf { it.isFinite() }?.coerceIn(.5, 16.0) ?: 5.0,
        restDays = value.restDays.filter { it in 1..7 }.toSet(),
        reminderMinutes = value.reminderMinutes.coerceIn(0, 1439),
        language = value.language.takeIf { it in setOf("system", "en", "ar") } ?: "system",
        theme = value.theme.takeIf { it in setOf("SYSTEM", "LIGHT", "DARK") } ?: "SYSTEM",
        speedRatio = value.speedRatio.takeIf { it.isFinite() }?.coerceIn(.5, 2.5) ?: 1.0
    )
}

class PreferencesStore(val applicationContext: Context, val accountKey: String) {
    private val dataStore = PreferenceDataStoreFactory.create(
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
        produceFile = {
            val fileName =
                if (accountKey == "primary") "exam_countdown_settings" else "exam_countdown_settings_$accountKey"
            applicationContext.preferencesDataStoreFile(fileName)
        }
    )

    private object Keys {
        val hours = doublePreferencesKey("daily_hours")
        val rest = stringSetPreferencesKey("rest_days")
        val reminder = intPreferencesKey("reminder_minutes")
        val alerts = booleanPreferencesKey("exam_alerts")
        val language = stringPreferencesKey("language")
        val theme = stringPreferencesKey("theme")
        val ratio = doublePreferencesKey("speed_ratio")
        val onboarding = booleanPreferencesKey("onboarding_complete")
        val dailyReminderEnabled = booleanPreferencesKey("daily_reminder_enabled")
    }

    val values: Flow<AppPreferences> = dataStore.data.map(::readPreferences)

    suspend fun update(transform: (AppPreferences) -> AppPreferences) {
        dataStore.edit { p ->
            val updated = PreferencesRules.normalize(transform(readPreferences(p)))
            p[Keys.hours] = updated.dailyHours
            p[Keys.rest] = updated.restDays.map(Int::toString).toSet()
            p[Keys.reminder] = updated.reminderMinutes
            p[Keys.alerts] = updated.examAlerts
            p[Keys.language] = updated.language
            p[Keys.theme] = updated.theme
            p[Keys.ratio] = updated.speedRatio
            p[Keys.onboarding] = updated.onboardingComplete
            p[Keys.dailyReminderEnabled] = updated.dailyReminderEnabled
        }
    }

    private fun readPreferences(preferences: Preferences): AppPreferences =
        PreferencesRules.normalize(
            AppPreferences(
                dailyHours = preferences[Keys.hours] ?: 5.0,
                restDays = (preferences[Keys.rest] ?: setOf("5"))
                    .mapNotNull(String::toIntOrNull)
                    .toSet(),
                reminderMinutes = preferences[Keys.reminder] ?: 1200,
                examAlerts = preferences[Keys.alerts] ?: true,
                language = preferences[Keys.language] ?: "system",
                theme = preferences[Keys.theme] ?: "SYSTEM",
                speedRatio = preferences[Keys.ratio] ?: 1.0,
                onboardingComplete = preferences[Keys.onboarding] ?: false,
                dailyReminderEnabled = preferences[Keys.dailyReminderEnabled] ?: true
            )
        )
}
