package com.examcountdown.app.domain

import java.time.LocalDate

data class ParsedScheduleSubject(
    val name: String,
    val examDate: LocalDate,
    val topics: List<Pair<String, Double>>,
    val examTime: String? = null,
    val classSchedule: String? = null,
    val additionalInfo: String? = null,
    val lectureSlots: List<ParsedLectureSlot> = emptyList()
)

data class ParsedLectureSlot(
    val dayOfWeek: Int,
    val startMinute: Int,
    val endMinute: Int,
    val title: String = "Class"
)

object ScheduleFileParser {
    fun parse(text: String, today: LocalDate): List<ParsedScheduleSubject> {
        val result = mutableListOf<ParsedScheduleSubject>()
        val csvRows = linkedMapOf<Pair<String, LocalDate>, CsvSchedule>()
        var name = ""
        var date: LocalDate? = null
        var examTime: String? = null
        var classSchedule: String? = null
        var additionalInfo: String? = null
        var invalidDate = false
        val topics = mutableListOf<Pair<String, Double>>()
        var csvColumns: CsvColumns? = null

        fun flushBlock() {
            val validDate = date?.takeIf { it.isAfter(today) }
            if (name.isNotBlank() && !invalidDate && validDate != null && topics.isNotEmpty()) {
                result += ParsedScheduleSubject(
                    name.trim(),
                    validDate,
                    topics.toList(),
                    examTime,
                    classSchedule,
                    additionalInfo
                )
            }
            topics.clear()
        }

        text.lineSequence().map(String::trim).filter(String::isNotEmpty).forEach { line ->
            val cells = splitCsv(line)
            val detectedColumns = detectHeader(cells)
            if (detectedColumns != null) {
                flushBlock()
                name = ""; date = null; examTime = null; classSchedule = null; additionalInfo =
                    null; invalidDate = false
                csvColumns = detectedColumns
                return@forEach
            }
            val columns = csvColumns
            if (columns != null) {
                val subject = cells.getOrNull(columns.subject)?.trim().orEmpty()
                val parsedDate = cells.getOrNull(columns.examDate)?.trim()
                    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                val topicName = cells.getOrNull(columns.topic)?.trim().orEmpty()
                val hours = cells.getOrNull(columns.hours)?.trim()?.toDoubleOrNull()
                if (subject.isNotBlank() && parsedDate?.isAfter(today) == true && topicName.isNotBlank() && hours != null && hours > 0 && hours.isFinite()) {
                    val schedule = csvRows.getOrPut(subject to parsedDate) { CsvSchedule() }
                    schedule.topics += topicName to hours
                    columns.examTime?.let {
                        cells.getOrNull(it)?.trim()?.takeIf(String::isNotBlank)
                    }?.let { schedule.examTime = it }
                    columns.classSchedule?.let {
                        cells.getOrNull(it)?.trim()?.takeIf(String::isNotBlank)
                    }?.let { schedule.classSchedule = it }
                    columns.additionalInfo?.let {
                        cells.getOrNull(it)?.trim()?.takeIf(String::isNotBlank)
                    }?.let { schedule.additionalInfo = it }
                }
                return@forEach
            }

            val lower = line.lowercase()
            when {
                lower.startsWith("subject:") -> {
                    flushBlock(); name = line.substringAfter(':').trim(); date = null; examTime =
                        null; classSchedule = null; additionalInfo = null; invalidDate = false
                }

                lower.startsWith("exam:") || lower.startsWith("exam date:") -> {
                    val value = line.substringAfter(':').trim()
                    val parsed = runCatching { LocalDate.parse(value.take(10)) }.getOrNull()
                    if (parsed == null || !parsed.isAfter(today)) invalidDate = true else {
                        date = parsed
                        examTime =
                            value.drop(10).trim().trimStart(',', ' ').takeIf(String::isNotBlank)
                    }
                }

                lower.startsWith("topic:") && name.isNotBlank() -> {
                    parseTopic(line.substringAfter(':'))?.let(topics::add)
                }

                (lower.startsWith("class:") || lower.startsWith("schedule:")) && name.isNotBlank() -> classSchedule =
                    line.substringAfter(':').trim().takeIf(String::isNotBlank)

                (lower.startsWith("notes:") || lower.startsWith("info:")) && name.isNotBlank() -> additionalInfo =
                    line.substringAfter(':').trim().takeIf(String::isNotBlank)

                else -> {
                    val rowDate = cells.getOrNull(1)
                        ?.let { runCatching { LocalDate.parse(it.trim()) }.getOrNull() }
                    if (cells.size >= 3 && rowDate?.isAfter(today) == true && cells[0].isNotBlank()) {
                        val rowName = cells[0].trim()
                        val rowTopics = mutableListOf<Pair<String, Double>>()
                        val directHours = cells.getOrNull(3)?.trim()?.toDoubleOrNull()
                        if (directHours != null) {
                            val topic = cells[2].trim()
                            if (topic.isNotBlank() && directHours > 0 && directHours.isFinite()) rowTopics += topic to directHours
                        } else {
                            cells.drop(2).mapNotNullTo(rowTopics, ::parseTopic)
                        }
                        if (rowTopics.isNotEmpty()) csvRows.getOrPut(rowName to rowDate) { CsvSchedule() }.topics.addAll(
                            rowTopics
                        )
                    } else if (name.isNotBlank() && cells.size >= 2) {
                        parseTopic(cells.joinToString(","))?.let(topics::add)
                    }
                }
            }
        }
        flushBlock()
        csvRows.forEach { (key, row) ->
            result += ParsedScheduleSubject(
                key.first,
                key.second,
                row.topics.toList(),
                row.examTime,
                row.classSchedule,
                row.additionalInfo
            )
        }
        return result
    }

    private data class CsvSchedule(
        val topics: MutableList<Pair<String, Double>> = mutableListOf(),
        var examTime: String? = null,
        var classSchedule: String? = null,
        var additionalInfo: String? = null
    )

    private data class CsvColumns(
        val subject: Int,
        val examDate: Int,
        val topic: Int,
        val hours: Int,
        val examTime: Int?,
        val classSchedule: Int?,
        val additionalInfo: Int?
    )

    private fun detectHeader(cells: List<String>): CsvColumns? {
        fun indexOf(vararg names: String) = cells.indexOfFirst { cell ->
            cell.trim().lowercase().replace(" ", "").replace("_", "") in names
        }

        val subject = indexOf("subject", "course", "class")
        val date = indexOf("examdate", "date", "exam")
        val topic = indexOf("topic", "chapter", "unit")
        val hours = indexOf("hours", "estimatedhours", "studyhours", "duration")
        val time = indexOf("examtime", "time")
        val schedule = indexOf("classschedule", "classes", "schedule")
        val notes = indexOf("additionalinfo", "notes", "info", "details")
        return if (subject >= 0 && date >= 0 && topic >= 0 && hours >= 0) CsvColumns(
            subject,
            date,
            topic,
            hours,
            time.takeIf { it >= 0 },
            schedule.takeIf { it >= 0 },
            notes.takeIf { it >= 0 }) else null
    }

    private fun parseTopic(raw: String): Pair<String, Double>? {
        val cells = splitCsv(raw)
        val commaHours = cells.lastOrNull()?.trim()?.toDoubleOrNull()
        val colonParts =
            if (commaHours == null && cells.size == 1) cells.single().split(":") else emptyList()
        val hours = commaHours ?: colonParts.lastOrNull()?.trim()?.toDoubleOrNull() ?: return null
        val title = if (commaHours != null) cells.dropLast(1).joinToString(",")
            .trim() else colonParts.dropLast(1).joinToString(":").trim()
        return (title to hours).takeIf { title.isNotBlank() && hours > 0 && hours.isFinite() }
    }

    private fun splitCsv(line: String): List<String> {
        val cells = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var index = 0
        while (index < line.length) {
            val character = line[index]
            when {
                character == '"' && quoted && line.getOrNull(index + 1) == '"' -> {
                    cell.append('"'); index++
                }

                character == '"' -> quoted = !quoted
                character == ',' && !quoted -> {
                    cells += cell.toString(); cell.clear()
                }

                else -> cell.append(character)
            }
            index++
        }
        cells += cell.toString()
        return cells
    }
}
