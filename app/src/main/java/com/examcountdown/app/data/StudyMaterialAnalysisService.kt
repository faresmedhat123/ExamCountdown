package com.examcountdown.app.data

import android.content.ContentResolver
import android.net.Uri
import android.util.Base64
import com.examcountdown.app.domain.ParsedScheduleSubject
import com.examcountdown.app.domain.LectureSlotRules
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Url
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import java.net.SocketTimeoutException

@Serializable
data class StudyMaterialAnalysisRequest(
    val fileName: String,
    val mimeType: String,
    val contentBase64: String
)

@Serializable
data class StudyMaterialSummaryRequest(val text: String)
@Serializable
data class SummaryResult(val summary: String, val questions: List<String>)
@Serializable
data class StudyMaterialAnalysisResponse(val subjects: List<AnalyzedSubject> = emptyList())
@Serializable
data class AnalyzedSubject(
    val name: String,
    val examDate: String,
    val topics: List<AnalyzedTopic>,
    val examTime: String? = null,
    val classSchedule: String? = null,
    val additionalInfo: String? = null,
    val lectureSlots: List<AnalyzedLectureSlot> = emptyList()
)

@Serializable
data class AnalyzedTopic(val title: String, val hours: Double)
@Serializable
data class AnalyzedLectureSlot(
    val dayOfWeek: Int,
    val startMinute: Int,
    val endMinute: Int,
    val title: String = "Class"
)

private interface StudyMaterialAnalysisApi {
    @POST
    suspend fun analyze(
        @Url endpoint: String,
        @Body request: StudyMaterialAnalysisRequest
    ): Response<StudyMaterialAnalysisResponse>

    @POST
    suspend fun summarize(
        @Url endpoint: String,
        @Body request: StudyMaterialSummaryRequest
    ): SummaryResult
}

class StudyMaterialAnalysisService(private val endpoint: String) {
    private val api = Retrofit.Builder().baseUrl("https://localhost/")
        .client(
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(110, TimeUnit.SECONDS)
                .callTimeout(120, TimeUnit.SECONDS)
                .build()
        )
        .addConverterFactory(Json {
            ignoreUnknownKeys = true
        }.asConverterFactory("application/json".toMediaType()))
        .build().create(StudyMaterialAnalysisApi::class.java)

    suspend fun analyze(
        resolver: ContentResolver,
        uri: Uri,
        fileName: String,
        mimeType: String
    ): List<ParsedScheduleSubject> {
        require(endpoint.startsWith("https://") && endpoint.removePrefix("https://").isNotBlank()) {
            "AI Vision is not configured. Set AI_ANALYSIS_ENDPOINT to the deployed HTTPS backend route ending in /api/v1/study-materials/analyze. The server must run the included vision backend with its Gemini key configured."
        }
        require(
            fileName.endsWith(".pdf", true) || listOf(
                ".png",
                ".jpg",
                ".jpeg",
                ".webp",
                ".bmp"
            ).any {
                fileName.endsWith(
                    it,
                    true
                )
            } || mimeType == "application/pdf" || mimeType.startsWith("image/")) { "AI analysis supports PDF and image files only." }
        val bytes = resolver.openInputStream(uri)?.use { input ->
            val out = java.io.ByteArrayOutputStream();
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val count =
                    input.read(buffer); if (count < 0) break; require(out.size() + count <= MAX_BYTES) { "File is larger than 10 MB." }; out.write(
                    buffer,
                    0,
                    count
                )
            }
            out.toByteArray()
        } ?: error("Could not read the selected file.")
        require(bytes.isNotEmpty()) { "The selected file is empty." }
        val response = try {
            val http = api.analyze(
                endpoint,
                StudyMaterialAnalysisRequest(
                    fileName,
                    mimeType,
                    Base64.encodeToString(bytes, Base64.NO_WRAP)
                )
            )
            if (!http.isSuccessful) {
                val detail = http.errorBody()?.string()?.let { body ->
                    runCatching { Json.parseToJsonElement(body).jsonObject["detail"]?.jsonPrimitive?.content }.getOrNull()
                }
                throw IllegalStateException(
                    detail?.takeIf(String::isNotBlank) ?: "AI backend returned HTTP ${http.code()}."
                )
            }
            http.body() ?: throw IllegalStateException("AI backend returned an empty response.")
        } catch (error: SocketTimeoutException) {
            throw IllegalStateException(
                "AI analysis timed out. Try a smaller file or retry when the backend is responsive.",
                error
            )
        } catch (error: IllegalStateException) {
            throw error
        } catch (error: Exception) {
            throw IllegalStateException(
                "AI analysis could not reach the backend. Check your connection and try again.",
                error
            )
        }
        val rows = response.subjects.map { row ->
            val date =
                runCatching { LocalDate.parse(row.examDate) }.getOrElse { error("The AI service returned an invalid exam date.") }
            require(row.name.isNotBlank() && date.isAfter(LocalDate.now()) && row.topics.isNotEmpty() && row.topics.all { it.title.isNotBlank() && it.hours > 0 && it.hours.isFinite() } && row.lectureSlots.all {
                LectureSlotRules.isValid(
                    com.examcountdown.app.domain.ParsedLectureSlot(
                        it.dayOfWeek,
                        it.startMinute,
                        it.endMinute,
                        it.title
                    )
                )
            }) { "The AI service returned incomplete or invalid study data." }
            ParsedScheduleSubject(
                row.name.trim(),
                date,
                row.topics.map { it.title.trim() to it.hours },
                row.examTime,
                row.classSchedule,
                row.additionalInfo,
                row.lectureSlots.map {
                    com.examcountdown.app.domain.ParsedLectureSlot(
                        it.dayOfWeek,
                        it.startMinute,
                        it.endMinute,
                        it.title
                    )
                })
        }
        require(rows.isNotEmpty()) { "The AI service did not find any future exams and study topics." }
        return rows
    }

    private companion object {
        const val MAX_BYTES = 10 * 1024 * 1024
    }
}

class SecureSummaryService(private val endpoint: String) {
    private val api = Retrofit.Builder().baseUrl("https://localhost/")
        .client(OkHttpClient.Builder().callTimeout(60, TimeUnit.SECONDS).build())
        .addConverterFactory(Json {
            ignoreUnknownKeys = true
        }.asConverterFactory("application/json".toMediaType()))
        .build().create(StudyMaterialAnalysisApi::class.java)

    suspend fun summarize(text: String): SummaryResult {
        require(endpoint.startsWith("https://")) { "Topic summaries are unavailable until AI_SUMMARY_ENDPOINT points to your secure HTTPS backend." }
        require(text.isNotBlank() && text.length <= 4000) { "Enter up to 4,000 characters of study text." }
        val result = try {
            api.summarize(endpoint, StudyMaterialSummaryRequest(text))
        } catch (error: Exception) {
            throw IllegalStateException(
                "AI summary failed. Check your connection and backend service, then try again.",
                error
            )
        }
        require(result.summary.isNotBlank() && result.questions.isNotEmpty()) { "The AI service returned an incomplete summary." }
        return result
    }
}
