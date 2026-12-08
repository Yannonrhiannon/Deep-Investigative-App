package com.example.audio

import android.util.Log
import com.example.crypto.CryptoEngine
import com.example.crypto.SecureStorageManager
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.util.UUID
import javax.crypto.SecretKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "InterviewAudioService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_INLINE_AUDIO_BYTES = 19 * 1024 * 1024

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
  "deadline exceeded"
)

data class EncryptedVoiceMemo(
  val id: String,
  val sourceCodename: String,
  val title: String,
  val encryptedFileName: String,
  val sha256Checksum: String,
  val durationSeconds: Int,
  val timestamp: Long
)

data class InterviewAnalysisResult(
  val memoTitle: String,
  val extractedAdmissions: List<String>,
  val contradictionsFound: List<String>,
  val crossExaminationQuestions: List<String>,
  val psychologicalAssessment: String,
  val verbatimTranscript: String = ""
)

class InterviewAudioService(
  private val storageManager: SecureStorageManager
) {
  private val interviewSchema = Schema.obj(
    properties = mapOf(
      "verbatimTranscript" to Schema.string(
        description = "Complete verbatim transcription of the audio recording or normalized transcript text"
      ),
      "extractedAdmissions" to Schema.array(
        items = Schema.string(),
        description = "Explicit or implicit admissions of wrongdoing, kickbacks, or negligence"
      ),
      "contradictionsFound" to Schema.array(
        items = Schema.string(),
        description = "Internal contradictions, timeline discrepancies, or evasive claims"
      ),
      "crossExaminationQuestions" to Schema.array(
        items = Schema.string(),
        description = "Precise cross-examination questions to corner the subject or locate corroborating records"
      ),
      "psychologicalAssessment" to Schema.string(
        description = "Tactical evaluation of demeanor, credibility posture, and investigative vulnerabilities"
      )
    ),
    optionalProperties = listOf("verbatimTranscript")
  )

  private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = interviewSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      }
    )

  private val primaryModel by lazy {
    createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
  }

  private val fallbackModel by lazy {
    createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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
    block: suspend (GenerativeModel) -> T
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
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
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  /**
   * Encrypts interview notes/audio payload directly to AES-256-GCM vault with zero plaintext disk exposure.
   */
  suspend fun storeEncryptedMemo(
    title: String,
    sourceCodename: String,
    rawTextOrAudioData: ByteArray,
    durationSeconds: Int,
    masterKey: SecretKey
  ): EncryptedVoiceMemo = withContext(Dispatchers.IO) {
    val checksum = CryptoEngine.computeSha256(rawTextOrAudioData)
    val (encFile, _, _) = storageManager.storeEncryptedData(rawTextOrAudioData, masterKey)

    return@withContext EncryptedVoiceMemo(
      id = "memo-${UUID.randomUUID().toString().take(8)}",
      sourceCodename = sourceCodename,
      title = title,
      encryptedFileName = encFile,
      sha256Checksum = checksum,
      durationSeconds = durationSeconds,
      timestamp = System.currentTimeMillis()
    )
  }

  /**
   * Transcribes live recorded whistleblower audio via multimodal Gemini input and extracts
   * admissions, contradictions, and cross-examination questions in a single forensic pass.
   */
  suspend fun transcribeAndAnalyzeAudio(
    memoTitle: String,
    audioBytes: ByteArray,
    mimeType: String = "audio/mp4",
    investigationContext: String
  ): InterviewAnalysisResult {
    require(audioBytes.isNotEmpty()) { "Audio buffer is empty." }
    require(audioBytes.size <= MAX_INLINE_AUDIO_BYTES) {
      "Audio clip exceeds 19MB inline limit; shorten recording."
    }

    val multimodalPrompt: Content = content {
      inlineData(audioBytes, mimeType)
      text(
        """
        You are a seasoned investigative journalist and forensic audio analyst.
        Listen carefully to the attached confidential interview audio recording.
        INTERVIEW TITLE: "$memoTitle"
        INVESTIGATIVE CONTEXT: "$investigationContext"

        Provide:
        1. Accurate verbatim transcription in "verbatimTranscript".
        2. Explicit or implicit admissions of wrongdoing, kickbacks, or negligence.
        3. Internal contradictions, timeline discrepancies, or evasive phrasing.
        4. Precise cross-examination follow-up questions to corroborate or confront the claims.
        5. A tactical demeanor and credibility posture assessment.
        """.trimIndent()
      )
    }

    return executeStreamingStructuredAnalysis(memoTitle) { model ->
      val buffer = StringBuilder()
      model.generateContentStream(multimodalPrompt).collect { chunk ->
        buffer.append(chunk.text.orEmpty())
      }
      buffer.toString()
    }
  }

  /**
   * Analyzes text interview statements using Gemini 4 Hydrogen (with 3.5 Flash-Lite fallback),
   * extracting admissions, contradictions, and cross-examination questions.
   */
  suspend fun analyzeInterview(
    memoTitle: String,
    interviewTranscript: String,
    investigationContext: String
  ): InterviewAnalysisResult {
    val prompt = """
      You are a seasoned investigative reporter and forensic interview interrogator.
      Analyze the following confidential whistleblower interview transcript:

      INTERVIEW TITLE: "$memoTitle"
      TRANSCRIPT: "$interviewTranscript"
      INVESTIGATIVE CONTEXT: "$investigationContext"

      Identify:
      1. Explicit or implicit admissions of wrongdoing, kickbacks, or negligence.
      2. Internal contradictions, timeline discrepancies, or evasive rhetoric.
      3. Precise cross-examination questions designed to corner the subject or extract corroborating documents.
      4. Psychological and credibility assessment of the subject's posture.
    """.trimIndent()

    return executeStreamingStructuredAnalysis(memoTitle, defaultTranscript = interviewTranscript) { model ->
      val buffer = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        buffer.append(chunk.text.orEmpty())
      }
      buffer.toString()
    }
  }

  private suspend fun executeStreamingStructuredAnalysis(
    memoTitle: String,
    defaultTranscript: String = "",
    streamCall: suspend (GenerativeModel) -> String
  ): InterviewAnalysisResult {
    return try {
      val jsonString = runWithFallback { model -> streamCall(model) }
      if (jsonString.isBlank()) {
        throw IllegalStateException("Model returned empty structured output.")
      }

      val root = JSONObject(jsonString)
      val verbatim = root.optString("verbatimTranscript", defaultTranscript)
      val assessment = root.optString("psychologicalAssessment", "Tactical assessment completed.")

      val admissions = mutableListOf<String>()
      root.optJSONArray("extractedAdmissions")?.let { arr ->
        for (i in 0 until arr.length()) admissions.add(arr.optString(i))
      }

      val contradictions = mutableListOf<String>()
      root.optJSONArray("contradictionsFound")?.let { arr ->
        for (i in 0 until arr.length()) contradictions.add(arr.optString(i))
      }

      val questions = mutableListOf<String>()
      root.optJSONArray("crossExaminationQuestions")?.let { arr ->
        for (i in 0 until arr.length()) questions.add(arr.optString(i))
      }

      InterviewAnalysisResult(
        memoTitle = memoTitle,
        extractedAdmissions = admissions,
        contradictionsFound = contradictions,
        crossExaminationQuestions = questions,
        psychologicalAssessment = assessment,
        verbatimTranscript = verbatim
      )
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Interview analysis timed out", e)
      throw IllegalStateException("Interview analysis timed out. Please retry.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Interview analysis failed", e)
      throw e
    }
  }
}
