package com.examcountdown.app.domain

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.zip.ZipInputStream

object ScheduleXlsxParser {
    private const val MAX_UNCOMPRESSED_XML = 24 * 1024 * 1024

    fun readText(input: InputStream): String {
        val entries = linkedMapOf<String, ByteArray>()
        var expandedBytes = 0
        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) {
                    val bytes = readBoundedEntry(zip, MAX_UNCOMPRESSED_XML - expandedBytes)
                    expandedBytes += bytes.size
                    if (entry.name.startsWith("xl/") && entry.name.endsWith(".xml")) entries[entry.name] =
                        bytes
                }
                zip.closeEntry()
            }
        }
        val sheetName =
            entries.keys.filter { it.matches(Regex("xl/worksheets/sheet\\d+\\.xml")) }.sorted()
                .firstOrNull()
                ?: error("No worksheet was found in this Excel file.")
        val sharedStrings = entries["xl/sharedStrings.xml"]?.let(::parseSharedStrings).orEmpty()
        val rows = parseSheet(entries.getValue(sheetName), sharedStrings)
        require(rows.isNotEmpty()) { "The worksheet is empty." }
        val header = rows.first().map(::normalizeHeader)
        val dateColumn = header.indexOfFirst { it in setOf("examdate", "date", "exam") }
        val timeColumn = header.indexOfFirst { it in setOf("examtime", "time") }
        val converted = rows.mapIndexed { rowIndex, row ->
            row.mapIndexed { column, cell ->
                when {
                    rowIndex == 0 -> cell
                    column == dateColumn -> excelDate(cell)
                    column == timeColumn -> excelTime(cell)
                    else -> cell
                }
            }
        }
        return converted.joinToString("\n") { row -> row.joinToString(",") { csvCell(it) } }
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val parser = parser(bytes)
        val result = mutableListOf<String>()
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "si") {
                val value = StringBuilder()
                while (parser.next() != XmlPullParser.END_DOCUMENT) {
                    if (parser.eventType == XmlPullParser.START_TAG && parser.name == "t") value.append(
                        parser.nextText()
                    )
                    else if (parser.eventType == XmlPullParser.END_TAG && parser.name == "si") break
                }
                result += value.toString()
            }
        }
        return result
    }

    private fun parseSheet(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val parser = parser(bytes)
        val rows = mutableListOf<List<String>>()
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType != XmlPullParser.START_TAG || parser.name != "row") continue
            val cells = sortedMapOf<Int, String>()
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.END_TAG && parser.name == "row") break
                if (parser.eventType != XmlPullParser.START_TAG || parser.name != "c") continue
                val column = columnIndex(parser.getAttributeValue(null, "r").orEmpty())
                val type = parser.getAttributeValue(null, "t").orEmpty()
                val value = StringBuilder()
                while (parser.next() != XmlPullParser.END_DOCUMENT) {
                    if (parser.eventType == XmlPullParser.END_TAG && parser.name == "c") break
                    if (parser.eventType == XmlPullParser.START_TAG && parser.name in setOf(
                            "v",
                            "t"
                        )
                    ) value.append(parser.nextText())
                }
                val raw = value.toString()
                val resolved = if (type == "s") sharedStrings.getOrNull(raw.toIntOrNull() ?: -1)
                    .orEmpty() else raw
                cells[column] = resolved
            }
            if (cells.isNotEmpty()) rows += (0..cells.lastKey()).map { cells[it].orEmpty() }
        }
        return rows
    }

    private fun parser(bytes: ByteArray): XmlPullParser =
        XmlPullParserFactory.newInstance().newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
            setInput(ByteArrayInputStream(bytes), StandardCharsets.UTF_8.name())
        }

    private fun readBoundedEntry(input: InputStream, remainingLimit: Int): ByteArray {
        require(remainingLimit > 0) { "Spreadsheet contents exceed the supported size." }
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            require(output.size() + count <= remainingLimit) { "Spreadsheet contents exceed the supported size." }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private fun columnIndex(reference: String): Int {
        val letters = reference.takeWhile(Char::isLetter).uppercase()
        return letters.fold(0) { value, letter -> value * 26 + (letter - 'A' + 1) } - 1
    }

    private fun normalizeHeader(value: String) =
        value.trim().lowercase().replace(" ", "").replace("_", "")

    private fun excelDate(value: String): String {
        val serial = value.toDoubleOrNull() ?: return value
        if (serial < 1 || serial > 2_958_465) return value
        return LocalDate.of(1899, 12, 30).plusDays(serial.toLong()).toString()
    }

    private fun excelTime(value: String): String {
        val fraction = value.toDoubleOrNull() ?: return value
        if (fraction !in 0.0..1.0) return value
        val minutes = (fraction * 24 * 60).toInt().coerceIn(0, 1439)
        return LocalTime.of(minutes / 60, minutes % 60).format(DateTimeFormatter.ofPattern("HH:mm"))
    }

    private fun csvCell(value: String) =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"${
            value.replace(
                "\"",
                "\"\""
            )
        }\"" else value
}
