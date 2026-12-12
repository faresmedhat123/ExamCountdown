package com.examcountdown.app.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleFileParserTest {
    private val today = LocalDate.of(2026, 1, 1)

    @Test fun parsesSubjectExamAndTopicLines() {
        val result = ScheduleFileParser.parse("Subject: Biology\nExam: 2026-02-10\nTopic: Cells, 2.5\nTopic: Genetics, 3", today)
        assertEquals(1, result.size)
        assertEquals("Biology", result.single().name)
        assertEquals(2, result.single().topics.size)
        assertEquals(2.5, result.single().topics.first().second, .001)
    }

    @Test fun rejectsPastDatesAndInvalidHours() {
        val result = ScheduleFileParser.parse("Subject: Math\nExam: 2025-12-31\nTopic: Algebra, 2\nSubject: Science\nExam: 2026-02-01\nTopic: Physics, -1", today)
        assertTrue(result.isEmpty())
    }

    @Test fun parsesMultipleSubjectsWithoutMergingTopics() {
        val text = "Subject: Biology\nExam: 2026-03-01\nTopic: Cells, 2\nSubject: Math\nExam: 2026-04-01\nTopic: Algebra, 1"
        val parsed = ScheduleFileParser.parse(text, today)
        assertEquals(listOf("Biology", "Math"), parsed.map { it.name })
        assertEquals(listOf("Cells", "Algebra"), parsed.map { it.topics.single().first })
    }

    @Test fun parsesHeaderCsvAndGroupsTopicsBySubjectAndExamDate() {
        val text = "Subject,Exam Date,Topic,Hours\n\"Biology, advanced\",2026-02-10,\"Cells, membranes\",2.5\n\"Biology, advanced\",2026-02-10,Genetics,3"
        val parsed = ScheduleFileParser.parse(text, today)
        assertEquals(1, parsed.size)
        assertEquals("Biology, advanced", parsed.single().name)
        assertEquals(listOf("Cells, membranes", "Genetics"), parsed.single().topics.map { it.first })
        assertEquals(listOf(2.5, 3.0), parsed.single().topics.map { it.second })
    }

    @Test fun retainsOptionalExamTimeClassScheduleAndNotes() {
        val text = "Subject: Chemistry\nExam: 2026-02-02, 10:30 AM\nClass: Tue 8:30-10:00\nNotes: Bring calculator\nTopic: Reactions, 2"
        val parsed = ScheduleFileParser.parse(text, today).single()
        assertEquals("10:30 AM", parsed.examTime)
        assertEquals("Tue 8:30-10:00", parsed.classSchedule)
        assertEquals("Bring calculator", parsed.additionalInfo)
    }

    @Test fun parsesTimetableMetadataColumnsFromCsv() {
        val text = "Subject,Exam Date,Topic,Hours,Exam Time,Class Schedule,Notes\nPhysics,2026-04-02,Mechanics,4,11:00 AM,Mon 8:00-9:30,Bring calculator"
        val parsed = ScheduleFileParser.parse(text, today).single()
        assertEquals("11:00 AM", parsed.examTime)
        assertEquals("Mon 8:00-9:30", parsed.classSchedule)
        assertEquals("Bring calculator", parsed.additionalInfo)
    }
}
