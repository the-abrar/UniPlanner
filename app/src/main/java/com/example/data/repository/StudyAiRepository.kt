package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Log
import com.example.data.local.StudyAiEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.UnknownHostException

data class StudyAiAnalysisResult(
  val summary: String,
  val keyPoints: List<String>,
  val formulas: List<String>,
  val likelyExamPoints: List<String> = emptyList(),
  val pageReferences: List<String> = emptyList(),
  val flashcards: List<StudyFlashcard> = emptyList(),
  val quizQuestions: List<QuizQuestion> = emptyList(),
)

data class QuizQuestion(
  val question: String,
  val options: List<String>,
  val correctAnswerIndex: Int,
  val explanation: String = "",
  val topicHint: String = "",
)

data class StudyFlashcard(
  val front: String,
  val back: String,
  val pageReference: String = "",
)

data class QuizScoreAttempt(
  val score: Int,
  val total: Int,
  val timestamp: Long,
)

data class AskNotesAnswer(
  val answer: String,
  val pageReference: String,
  val foundInFile: Boolean,
)

open class StudyAiException(message: String, cause: Throwable? = null) : Exception(message, cause)
class StudyAiOfflineException(message: String, cause: Throwable? = null) : StudyAiException(message, cause)
class StudyAiLimitException(message: String, cause: Throwable? = null) : StudyAiException(message, cause)

class StudyAiRepository(private val context: Context) {

  companion object {
    private const val TAG = "StudyAiRepository"
    private const val PRIMARY_MODEL = "gemini-4-hydrogen"
    private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    private const val PRIMARY_TIMEOUT_MS = 25_000L
    private const val FALLBACK_TIMEOUT_MS = 35_000L
    private const val MAX_INLINE_PDF_BYTES = 20 * 1024 * 1024

    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
      "unavailable",
      "overloaded",
      "high demand",
      "resource exhausted",
      "resource_exhausted",
      "quota",
      "rate limit",
      "too many requests",
      "deadline exceeded",
    )

    internal fun parseStudyAiJson(jsonText: String): StudyAiAnalysisResult {
      val json = JSONObject(jsonText)
      val summary = json.optString("summary", "").ifBlank { "No summary available." }

      val keyPoints = parseStringArray(json.optJSONArray("keyPoints"))
      val formulas = parseStringArray(json.optJSONArray("formulas"))
      val likelyExamPoints = parseStringArray(json.optJSONArray("likelyExamPoints"))
      val pageReferences = parseStringArray(json.optJSONArray("pageReferences"))

      val flashcardsArray = json.optJSONArray("flashcards") ?: JSONArray()
      val flashcards = buildList {
        for (i in 0 until flashcardsArray.length()) {
          val obj = flashcardsArray.optJSONObject(i) ?: continue
          val front = obj.optString("front", "").trim()
          val back = obj.optString("back", "").trim()
          val pageRef = obj.optString("pageRef", "").trim()
          if (front.isNotBlank() && back.isNotBlank()) {
            add(StudyFlashcard(front, back, pageRef))
          }
        }
      }

      val quizArray = json.optJSONArray("quiz") ?: JSONArray()
      val quizQuestions = mutableListOf<QuizQuestion>()
      for (i in 0 until quizArray.length()) {
        val qObj = quizArray.optJSONObject(i) ?: continue
        val qText = qObj.optString("question", "").trim()
        val optArr = qObj.optJSONArray("options") ?: JSONArray()
        val opts = (0 until optArr.length())
          .map { optArr.optString(it, "").trim() }
          .filter { it.isNotBlank() }
        val correct = qObj.optInt("correctAnswerIndex", 0)
          .coerceIn(0, (opts.size - 1).coerceAtLeast(0))
        val explanation = qObj.optString("explanation", "").trim()
        val topicHint = qObj.optString("topicHint", "").trim()
        if (qText.isNotBlank() && opts.isNotEmpty()) {
          quizQuestions.add(
            QuizQuestion(
              question = qText,
              options = opts,
              correctAnswerIndex = correct,
              explanation = explanation,
              topicHint = topicHint,
            ),
          )
        }
      }

      return StudyAiAnalysisResult(
        summary = summary,
        keyPoints = keyPoints,
        formulas = formulas,
        likelyExamPoints = likelyExamPoints,
        pageReferences = pageReferences,
        flashcards = flashcards,
        quizQuestions = quizQuestions,
      )
    }

    internal fun parseAskNotesJson(jsonText: String): AskNotesAnswer {
      val json = JSONObject(jsonText)
      val foundInFile = json.optBoolean("foundInFile", false)
      val rawAnswer = json.optString("answer", "").trim()
      val pageReference = json.optString("pageReference", "").trim()
      val normalizedAnswer = if (!foundInFile || rawAnswer.isBlank() || rawAnswer.lowercase().contains("not found in this file")) {
        "Not found in this file."
      } else {
        rawAnswer
      }
      return AskNotesAnswer(
        answer = normalizedAnswer,
        pageReference = if (foundInFile) pageReference else "",
        foundInFile = foundInFile && normalizedAnswer != "Not found in this file.",
      )
    }

    internal fun parseStringArray(arr: JSONArray?): List<String> {
      if (arr == null) return emptyList()
      return (0 until arr.length())
        .map { arr.optString(it, "").trim() }
        .filter { it.isNotBlank() }
    }

    internal fun parseFlashcardsFromEntity(entity: StudyAiEntity): List<StudyFlashcard> {
      val explicit = runCatching {
        val arr = JSONArray(entity.flashcardsJson)
        buildList {
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val front = obj.optString("front", "").trim()
            val back = obj.optString("back", "").trim()
            val pageRef = obj.optString("pageRef", "").trim()
            if (front.isNotBlank() && back.isNotBlank()) {
              add(StudyFlashcard(front, back, pageRef))
            }
          }
        }
      }.getOrDefault(emptyList())

      if (explicit.isNotEmpty()) return explicit

      // Backwards-compatible fallback for Task 1 saved items
      val points = runCatching { parseStringArray(JSONArray(entity.keyPointsJson)) }.getOrDefault(emptyList())
      val formulas = runCatching { parseStringArray(JSONArray(entity.formulasJson)) }.getOrDefault(emptyList())
      val built = mutableListOf<StudyFlashcard>()
      points.forEachIndexed { idx, pt ->
        built.add(
          StudyFlashcard(
            front = "Key Concept ${idx + 1}",
            back = pt,
            pageReference = "",
          ),
        )
      }
      formulas.forEachIndexed { idx, f ->
        built.add(
          StudyFlashcard(
            front = "Important Formula ${idx + 1}",
            back = f,
            pageReference = "",
          ),
        )
      }
      return built
    }

    internal fun parseScoreHistory(historyJson: String): List<QuizScoreAttempt> {
      return runCatching {
        val arr = JSONArray(historyJson)
        buildList {
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val score = obj.optInt("score", 0)
            val total = obj.optInt("total", 0)
            val ts = obj.optLong("timestamp", 0L)
            if (total > 0) add(QuizScoreAttempt(score, total, ts))
          }
        }
      }.getOrDefault(emptyList())
    }
  }

  private val studySchema by lazy {
    Schema.obj(
      properties = mapOf(
        "summary" to Schema.string(description = "Concise academic summary of the study material"),
        "keyPoints" to Schema.array(
          items = Schema.string(),
          description = "5 to 8 key takeaways, appending '(p. X)' page numbers when visible",
        ),
        "formulas" to Schema.array(
          items = Schema.string(),
          description = "Important formulas, equations, or core definitions cleanly formatted (empty if none)",
        ),
        "likelyExamPoints" to Schema.array(
          items = Schema.string(),
          description = "3 to 5 likely exam questions, traps, or high-yield topics from the document",
        ),
        "pageReferences" to Schema.array(
          items = Schema.string(),
          description = "Topic-to-page index e.g. 'p. 3: Thevenin equivalent circuit' (empty if page numbers unavailable)",
        ),
        "flashcards" to Schema.array(
          items = Schema.obj(
            properties = mapOf(
              "front" to Schema.string(description = "Short concept question or prompt"),
              "back" to Schema.string(description = "Clear answer or formula explanation"),
              "pageRef" to Schema.string(description = "Optional page reference like 'p. 4'"),
            ),
          ),
          description = "6 to 8 concise flashcards for active recall",
        ),
        "quiz" to Schema.array(
          items = Schema.obj(
            properties = mapOf(
              "question" to Schema.string(description = "Quiz question text"),
              "options" to Schema.array(
                items = Schema.string(),
                description = "4 multiple choice options",
              ),
              "correctAnswerIndex" to Schema.integer(description = "0-based index of the correct option"),
              "explanation" to Schema.string(description = "Short explanation why the correct answer is right"),
              "topicHint" to Schema.string(description = "Short 2-5 word topic name for weak topic tracking"),
            ),
          ),
          description = "Multiple choice questions testing understanding",
        ),
      ),
    )
  }

  private val askNotesSchema by lazy {
    Schema.obj(
      properties = mapOf(
        "foundInFile" to Schema.boolean(description = "True ONLY if the attached PDF directly contains the answer"),
        "answer" to Schema.string(description = "Grounded answer from the PDF, or exactly 'Not found in this file.'"),
        "pageReference" to Schema.string(description = "Page number(s) in the PDF where found, or empty string if not found"),
      ),
    )
  }

  private val sharedSystemInstruction by lazy {
    content {
      text(
        "You are an academic study assistant. Analyze only the attached university PDF document. " +
          "Never invent external personal, email, or LMS data. Cite page numbers when visible in the document. " +
          "Return valid JSON matching the schema.",
      )
    }
  }

  private val askNotesSystemInstruction by lazy {
    content {
      text(
        "You are a strict PDF note assistant. Answer ONLY using facts explicitly stated in the attached PDF file. " +
          "Do NOT use outside knowledge or guess. If the question cannot be answered from the attached PDF alone, " +
          "set foundInFile to false, pageReference to '', and answer to 'Not found in this file.'.",
      )
    }
  }

  private fun createStudyModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = studySchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
      systemInstruction = sharedSystemInstruction,
    )

  private fun createAskNotesModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = askNotesSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
      systemInstruction = askNotesSystemInstruction,
    )

  private val primaryModel by lazy {
    createStudyModel(modelName = PRIMARY_MODEL, level = ThinkingLevel.LOW)
  }

  private val fallbackModel by lazy {
    createStudyModel(modelName = FALLBACK_MODEL, level = ThinkingLevel.MINIMAL)
  }

  private val primaryAskModel by lazy {
    createAskNotesModel(modelName = PRIMARY_MODEL, level = ThinkingLevel.LOW)
  }

  private val fallbackAskModel by lazy {
    createAskNotesModel(modelName = FALLBACK_MODEL, level = ThinkingLevel.MINIMAL)
  }

  private fun isInternetAvailable(): Boolean {
    return try {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return true
      val network = cm.activeNetwork ?: return false
      val capabilities = cm.getNetworkCapabilities(network) ?: return false
      capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    } catch (_: Exception) {
      true
    }
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel = primaryModel,
    fallback: GenerativeModel = fallbackModel,
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  private fun readPdfBytesWithinLimit(uri: Uri, fileName: String): Result<ByteArray> {
    val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
      val buffer = java.io.ByteArrayOutputStream()
      val chunk = ByteArray(16 * 1024)
      var total = 0
      while (true) {
        val read = stream.read(chunk)
        if (read <= 0) break
        total += read
        if (total > MAX_INLINE_PDF_BYTES) {
          return Result.failure(
            StudyAiException("This PDF is larger than the 20 MB upload limit. Please pick a smaller file."),
          )
        }
        buffer.write(chunk, 0, read)
      }
      buffer.toByteArray()
    } ?: return Result.failure(
      StudyAiException("Unable to open '$fileName'. Please select the PDF again."),
    )

    if (bytes.isEmpty()) {
      return Result.failure(StudyAiException("The selected PDF file is empty."))
    }
    return Result.success(bytes)
  }

  private fun mapAiException(e: Exception): StudyAiException {
    return when (e) {
      is QuotaExceededException -> StudyAiLimitException(
        "Free-tier AI usage limit reached right now. Please wait a minute and try again.",
        e,
      )
      is RequestTimeoutException -> StudyAiException(
        "Connection timed out while contacting Study AI. Please try again.",
        e,
      )
      is UnknownHostException -> StudyAiOfflineException(
        "No internet connection. Saved Study AI results remain available offline.",
        e,
      )
      is IOException -> StudyAiOfflineException(
        "Network error while contacting Study AI. Saved notes remain available offline.",
        e,
      )
      else -> {
        val msg = e.message.orEmpty().lowercase()
        when {
          "quota" in msg || "429" in msg || "resource exhausted" in msg || "rate limit" in msg ->
            StudyAiLimitException("Free-tier AI limit reached temporarily. Please wait a bit and try again.", e)
          "network" in msg || "unable to resolve host" in msg || "connect" in msg || "offline" in msg ->
            StudyAiOfflineException("No internet connection. Saved Study AI results remain available offline.", e)
          "403" in msg || "app check" in msg ->
            StudyAiException("App Check verification failed. Please ensure the app is running a verified build with internet access.", e)
          else -> StudyAiException(e.localizedMessage ?: "Failed to analyze PDF with Study AI.", e)
        }
      }
    }
  }

  suspend fun analyzePdf(
    uri: Uri,
    fileName: String,
    quizCount: Int = 5,
  ): Result<StudyAiAnalysisResult> = withContext(Dispatchers.IO) {
    if (!isInternetAvailable()) {
      return@withContext Result.failure(
        StudyAiOfflineException("No internet connection. Your previously saved Study AI notes remain available offline."),
      )
    }

    val safeQuizCount = if (quizCount >= 10) 10 else 5

    try {
      val bytesResult = readPdfBytesWithinLimit(uri, fileName)
      if (bytesResult.isFailure) {
        return@withContext Result.failure(bytesResult.exceptionOrNull()!!)
      }
      val bytes = bytesResult.getOrThrow()

      val prompt = content {
        inlineData(bytes = bytes, mimeType = "application/pdf")
        text(
          "Analyze this PDF study document ('$fileName') for a university student.\n" +
            "Return JSON matching the schema with:\n" +
            "1. summary: concise overview citing key sections.\n" +
            "2. keyPoints: 5-8 key study takeaways with page numbers like '(p. 2)' where possible.\n" +
            "3. formulas: clean formulas/equations or core definitions (empty array if none).\n" +
            "4. likelyExamPoints: 3-5 high-yield exam points or probable exam questions.\n" +
            "5. pageReferences: concise topic-to-page index e.g. 'p. 3: Kirchhoff voltage law'.\n" +
            "6. flashcards: 6-8 concise flashcards (front, back, pageRef).\n" +
            "7. quiz: EXACTLY $safeQuizCount multiple choice questions, each with 4 options, correctAnswerIndex (0-3), " +
            "a clear explanation for why the answer is right, and a short 2-5 word topicHint.",
        )
      }

      val jsonText = runWithFallback(primaryModel, fallbackModel) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            buffer.append(delta)
          }
        }
        buffer.toString()
      }

      if (jsonText.isBlank()) {
        return@withContext Result.failure(
          StudyAiException("Study AI returned an empty response. Please try again."),
        )
      }

      Result.success(parseStudyAiJson(jsonText))
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "PDF analysis timed out", e)
      Result.failure(
        StudyAiException("Request timed out while reading the PDF. Please try again or use a shorter PDF.", e),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Failed to analyze PDF", e)
      Result.failure(mapAiException(e))
    }
  }

  suspend fun askNotesFromPdf(
    uri: Uri,
    fileName: String,
    question: String,
  ): Result<AskNotesAnswer> = withContext(Dispatchers.IO) {
    if (!isInternetAvailable()) {
      return@withContext Result.failure(
        StudyAiOfflineException("No internet connection. Saved Study AI results remain available offline."),
      )
    }

    try {
      val bytesResult = readPdfBytesWithinLimit(uri, fileName)
      if (bytesResult.isFailure) {
        return@withContext Result.failure(bytesResult.exceptionOrNull()!!)
      }
      val bytes = bytesResult.getOrThrow()

      val prompt = content {
        inlineData(bytes = bytes, mimeType = "application/pdf")
        text(
          "Question about '$fileName': $question\n\n" +
            "Answer ONLY from this attached PDF. Include the page number if visible. " +
            "If the information is NOT in this PDF, set foundInFile=false and answer='Not found in this file.'.",
        )
      }

      val jsonText = runWithFallback(primaryAskModel, fallbackAskModel) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            buffer.append(delta)
          }
        }
        buffer.toString()
      }

      if (jsonText.isBlank()) {
        return@withContext Result.failure(
          StudyAiException("Study AI returned an empty answer. Please try again."),
        )
      }

      Result.success(parseAskNotesJson(jsonText))
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Ask notes timed out", e)
      Result.failure(
        StudyAiException("Request timed out while searching the PDF. Please try again.", e),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Failed to ask notes PDF", e)
      Result.failure(mapAiException(e))
    }
  }
}
