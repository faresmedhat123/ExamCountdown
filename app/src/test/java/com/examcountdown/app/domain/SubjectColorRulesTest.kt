package com.examcountdown.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SubjectColorRulesTest {
    @Test fun preservesSavedPaletteAndCustomColorsExactly() {
        listOf(0xFFE5484D.toInt(), 0xFF30A46C.toInt(), 0xFF123456.toInt()).forEach { assertEquals(it, SubjectColorRules.resolve(it)) }
    }
    @Test fun fallsBackForMissingOrTransparentLegacyColors() {
        assertEquals(SubjectColorRules.DEFAULT_COLOR, SubjectColorRules.resolve(null))
        assertEquals(SubjectColorRules.DEFAULT_COLOR, SubjectColorRules.resolve(0x00123456))
    }
}
