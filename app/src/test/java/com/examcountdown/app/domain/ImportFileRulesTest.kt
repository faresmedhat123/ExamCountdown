package com.examcountdown.app.domain

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream

class ImportFileRulesTest {
    @Test fun acceptsSupportedExtensionsAndMimeTypes() {
        listOf("plan.csv", "plan.txt", "plan.xlsx", "plan.pdf", "plan.png").forEach { assertTrue(ImportFileRules.isSupported(null, it)) }
        assertTrue(ImportFileRules.isSupported("image/heic", "document"))
        assertTrue(ImportFileRules.isSupported("text/csv", "export"))
    }
    @Test fun rejectsUnknownFormatsAndInvalidSizes() {
        assertFalse(ImportFileRules.isSupported("application/zip", "archive.zip"))
        assertFalse(ImportFileRules.isAllowedSize(0))
        assertTrue(ImportFileRules.isAllowedSize(ImportFileRules.MAX_BYTES))
        assertFalse(ImportFileRules.isAllowedSize(ImportFileRules.MAX_BYTES + 1))
    }
    @Test fun boundedReaderRejectsEmptyAndOversizedStreams() {
        assertThrows(IllegalArgumentException::class.java) { ScheduleImportFileReader.readBounded(ByteArrayInputStream(byteArrayOf())) }
        assertThrows(IllegalArgumentException::class.java) { ScheduleImportFileReader.readBounded(ByteArrayInputStream(ByteArray((ImportFileRules.MAX_BYTES + 1).toInt()))) }
    }
}
