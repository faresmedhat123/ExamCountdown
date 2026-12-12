package com.examcountdown.app.domain

import org.junit.Assert.*
import org.junit.Test

class LectureSlotRulesTest {
    @Test fun validatesStructuredRecurringSlots() {
        assertTrue(LectureSlotRules.isValid(ParsedLectureSlot(1, 9 * 60, 10 * 60, "Lecture")))
        assertFalse(LectureSlotRules.isValid(ParsedLectureSlot(0, 9 * 60, 10 * 60)))
        assertFalse(LectureSlotRules.isValid(ParsedLectureSlot(1, 10 * 60, 9 * 60)))
        assertFalse(LectureSlotRules.isValid(ParsedLectureSlot(1, 9 * 60, 10 * 60, " ")))
    }
}
