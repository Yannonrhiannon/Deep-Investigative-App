package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FactCheckService"

data class FactCheckVerdict(
  val claim: String,
  val status: String, // "VERIFIED", "QUESTIONABLE", "DEBUNKED", "UNVERIFIED"
  val credibilityScore: Int, // 0 - 100
  val analysis: String,
  val redFlags: List<String>,
  val corroboratingEvidenceNeeded: List<String>,
  val trustedSourceGuidance: String,
  val saferJournalisticPhrasing: String
)

sealed interface FactCheckUiState {
  data object Idle : FactCheckUiState
  data object Loading : FactCheckUiState
  data class Success(val verdict: FactCheckVerdict) : FactCheckUiState
  data class Error(val message: String) : FactCheckUiState
}

class FactCheckService {
  private val model by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.8-flash",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
      }
    )
  }

  /**
   * Verifies a specific suspicious claim extracted from research notes against trusted investigative standards.
   */
  suspend fun factCheckClaim(claim: String, surroundingContext: String = ""): FactCheckVerdict {
    val prompt = """
      You are an elite investigative journalism research assistant and senior fact-checker.
      Analyze the following suspicious claim from a reporter's research notes:

      CLAIM TO VERIFY: "$claim"
      SURROUNDING RESEARCH CONTEXT: "$surroundingContext"

      Verify this claim against established public records, official statistical databases, and known facts.
      Identify potential logical fallacies, unproven assumptions, defamatory liabilities, or known debunked narratives.

      Return ONLY a JSON object strictly following this structure:
      {
        "status": "VERIFIED" | "QUESTIONABLE" | "DEBUNKED" | "UNVERIFIED",
        "credibilityScore": <integer 0-100>,
        "analysis": "<detailed factual analysis and cross-check>",
        "redFlags": ["<red flag 1>", "<red flag 2>"],
        "corroboratingEvidenceNeeded": ["<primary source or document required to verify, e.g. SEC 10-K, FOIA, court transcript>"],
        "trustedSourceGuidance": "<specific government, academic, or institutional public records to consult>",
        "saferJournalisticPhrasing": "<libel-resistant wording that accurately attributes the evidence>"
      }
    """.trimIndent()

    return try {
      val response = withTimeout(60_000L) {
        model.generateContent(prompt)
      }
      val responseText = response.text ?: throw IllegalStateException("Model returned empty text.")

      parseVerdictJson(claim, responseText)
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Fact check request timed out", e)
      throw IllegalStateException("Verification timed out after 60 seconds. Please retry.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Gemini verification failed", e)
      throw e
    }
  }

  private fun parseVerdictJson(claim: String, jsonString: String): FactCheckVerdict {
    // Clean any leading or trailing markdown fences if present
    val cleanJson = jsonString
      .trim()
      .removePrefix("```json")
      .removePrefix("```")
      .removeSuffix("```")
      .trim()

    val root = JSONObject(cleanJson)
    val status = root.optString("status", "QUESTIONABLE")
    val credibility = root.optInt("credibilityScore", 50)
    val analysis = root.optString("analysis", "Verification analysis completed.")
    val trustedSources = root.optString("trustedSourceGuidance", "Consult primary agency documentation.")
    val safePhrasing = root.optString("saferJournalisticPhrasing", "Records allege...")

    val redFlags = mutableListOf<String>()
    root.optJSONArray("redFlags")?.let { arr ->
      for (i in 0 until arr.length()) {
        redFlags.add(arr.optString(i))
      }
    }

    val evidenceNeeded = mutableListOf<String>()
    root.optJSONArray("corroboratingEvidenceNeeded")?.let { arr ->
      for (i in 0 until arr.length()) {
        evidenceNeeded.add(arr.optString(i))
      }
    }

    return FactCheckVerdict(
      claim = claim,
      status = status,
      credibilityScore = credibility,
      analysis = analysis,
      redFlags = redFlags,
      corroboratingEvidenceNeeded = evidenceNeeded,
      trustedSourceGuidance = trustedSources,
      saferJournalisticPhrasing = safePhrasing
    )
  }
}
