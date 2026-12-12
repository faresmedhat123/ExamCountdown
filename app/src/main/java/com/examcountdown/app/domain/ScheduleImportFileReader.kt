package com.examcountdown.app.domain

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets

object ScheduleImportFileReader {
    fun readBounded(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            require(output.size() + count <= ImportFileRules.MAX_BYTES) { "File is larger than 10 MB." }
            output.write(buffer, 0, count)
        }
        require(output.size() > 0) { "The selected file is empty." }
        return output.toByteArray()
    }

    fun readUtf8(input: InputStream): String = String(readBounded(input), StandardCharsets.UTF_8)
}
