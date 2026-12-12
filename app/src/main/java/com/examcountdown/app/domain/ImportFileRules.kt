package com.examcountdown.app.domain

object ImportFileRules {
    const val MAX_BYTES: Long = 10L * 1024 * 1024
    private val imageExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp")

    fun isSupported(mimeType: String?, fileName: String): Boolean {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        return extension in setOf("csv", "txt", "xlsx", "pdf") || extension in imageExtensions ||
                mimeType in setOf(
            "text/csv",
            "text/plain",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/pdf"
        ) || mimeType?.startsWith("image/") == true
    }

    fun isAllowedSize(size: Long) = size in 1..MAX_BYTES
}
