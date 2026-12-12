package com.examcountdown.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PreferencesRulesTest {
    @Test fun identifiesThemeOnlyUpdatesWithoutTreatingOtherPreferenceChangesAsThemeOnly() {
        val before = AppPreferences(theme = "LIGHT")
        val after = before.copy(theme = "DARK")
        assertEquals(true, PreferencesRules.isThemeOnlyChange(before, after))
        assertEquals(false, PreferencesRules.isThemeOnlyChange(before, before))
        assertEquals(false, PreferencesRules.isThemeOnlyChange(before, after.copy(dailyHours = 6.0)))
    }

    @Test fun clampsAndRepairsStoredSettings() {
        val normalized = PreferencesRules.normalize(
            AppPreferences(dailyHours = Double.NaN, restDays = setOf(0, 5, 8), reminderMinutes = 1600, language = "xx", theme = "NEON", speedRatio = Double.POSITIVE_INFINITY)
        )
        assertEquals(5.0, normalized.dailyHours, 0.0)
        assertEquals(setOf(5), normalized.restDays)
        assertEquals(1439, normalized.reminderMinutes)
        assertEquals("system", normalized.language)
        assertEquals("SYSTEM", normalized.theme)
        assertEquals(1.0, normalized.speedRatio, 0.0)
    }

    @Test fun keepsValidArabicAndAllSevenWeekdays() {
        val normalized = PreferencesRules.normalize(AppPreferences(language = "ar", restDays = (1..7).toSet(), reminderMinutes = 0))
        assertEquals("ar", normalized.language)
        assertEquals((1..7).toSet(), normalized.restDays)
        assertEquals(0, normalized.reminderMinutes)
    }
}
