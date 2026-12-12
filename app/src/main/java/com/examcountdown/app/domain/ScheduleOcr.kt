package com.examcountdown.app.domain

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await

object ScheduleOcr {
    private const val MAX_PDF_PAGES = 12
    private const val MAX_DIMENSION = 1800
    private const val MAX_INPUT_BYTES = 10L * 1024 * 1024

    suspend fun readText(resolver: ContentResolver, uri: Uri, mimeType: String): String {
        val size = runCatching {
            resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        }.getOrDefault(-1L)
        val verifiedSize = if (size > 0) size else resolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
                if (total > MAX_INPUT_BYTES) break
            }
            total
        } ?: -1L
        require(verifiedSize in 1..MAX_INPUT_BYTES) { "File is empty, unreadable, or larger than 10 MB" }
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            if (mimeType == "application/pdf" || uri.lastPathSegment.orEmpty()
                    .endsWith(".pdf", true)
            ) {
                val descriptor =
                    resolver.openFileDescriptor(uri, "r") ?: error("Could not open PDF")
                return descriptor.use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        require(renderer.pageCount <= MAX_PDF_PAGES) { "PDF has too many pages (maximum $MAX_PDF_PAGES)" }
                        buildString {
                            for (index in 0 until renderer.pageCount) {
                                renderer.openPage(index).use { page ->
                                    val scale = minOf(
                                        1.0,
                                        MAX_DIMENSION.toDouble() / maxOf(page.width, page.height)
                                    )
                                    val bitmap = Bitmap.createBitmap(
                                        (page.width * scale).toInt().coerceAtLeast(1),
                                        (page.height * scale).toInt().coerceAtLeast(1),
                                        Bitmap.Config.ARGB_8888
                                    )
                                    try {
                                        page.render(
                                            bitmap,
                                            null,
                                            null,
                                            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                                        ); append(
                                            recognizer.process(
                                                InputImage.fromBitmap(
                                                    bitmap,
                                                    0
                                                )
                                            ).await().text
                                        ).append('\n')
                                    } finally {
                                        bitmap.recycle()
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val bounds =
                android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)
                ?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
                ?: error("Could not read image")
            require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Image is invalid or unsupported" }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_DIMENSION) sample *= 2
            val bitmap = resolver.openInputStream(uri)?.use { input ->
                android.graphics.BitmapFactory.decodeStream(
                    input,
                    null,
                    android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: error("Could not decode image")
            return try {
                recognizer.process(InputImage.fromBitmap(bitmap, 0)).await().text
            } finally {
                bitmap.recycle()
            }
        } finally {
            recognizer.close()
        }
    }
}
