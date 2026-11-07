package com.example.audio

import android.util.Log
import com.example.crypto.CryptoEngine
import com.example.crypto.SecureStorageManager
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.generationConfig
import java.nio.charset.StandardCharsets
import java.util.UUID
import javax.crypto.SecretKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "InterviewAudioService"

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
  val psychologicalAssessment: String
)

class InterviewAudioService(
  private val storageManager: SecureStorageManager
) {
  private val model by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.8-flash",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
      }
    )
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
   * Transcribes / analyzes interview statements using Gemini 3.8 Flash, extracting admissions,
   * detecting evasive responses, and constructing aggressive cross-examination questions.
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

      Return ONLY a JSON object:
      {
        "extractedAdmissions": ["<Admission 1>", "<Admission 2>"],
        "contradictionsFound": ["<Contradiction 1>", "<Contradiction 2>"],
        "crossExaminationQuestions": ["<Question 1>", "<Question 2>"],
        "psychologicalAssessment": "<Brief tactical evaluation of demeanor and potential vulnerability>"
      }
    """.trimIndent()

    return try {
      val response = withTimeout(60_000L) {
        model.generateContent(prompt)
      }
      val responseText = response.text ?: throw IllegalStateException("Model returned empty text.")

      val cleanJson = responseText.trim()
        .removePrefix("```json")
        .removePrefix("```")
        .removeSuffix("```")
        .trim()

      val root = JSONObject(cleanJson)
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
        psychologicalAssessment = assessment
      )
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Interview analysis timed out", e)
      throw IllegalStateException("Interview analysis timed out.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Interview analysis failed", e)
      throw e
    }
  }
}
