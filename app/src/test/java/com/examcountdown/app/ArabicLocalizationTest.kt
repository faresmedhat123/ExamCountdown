package com.examcountdown.app

import org.junit.Assert.assertEquals
import org.junit.Test

class ArabicLocalizationTest {
    @Test fun localizesRepresentativeCoreFlows() {
        assertEquals("تذكير الدراسة اليومي", localized("Daily study reminder", true))
        assertEquals("مهام اليوم: ٢ tasks, ٥ hours", localizeDigits(localized("Today: 2 tasks, 5 hours", true), true))
        assertEquals("تابع مواعيد امتحاناتك", localized("Know your exam dates", true))
        assertEquals("Daily study reminder", localized("Daily study reminder", false))
    }

    @Test fun localizesDigitsWithoutChangingPunctuation() {
        assertEquals("١٢:٠٥", localizeDigits("12:05", true))
        assertEquals("12:05", localizeDigits("12:05", false))
    }
}
