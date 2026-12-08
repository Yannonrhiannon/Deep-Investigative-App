package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "LegalScrubService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

data class FlaggedPhrase(
  val phrase: String,
  val legalRiskReason: String,
  val saferHedgedPhrasing: String
)

data class LegalScrubResult(
  val defamationRiskLevel: String,
  val overallAssessment: String,
  val flaggedStatements: List<FlaggedPhrase>,
  val devilsAdvocateChallenges: List<String>,
  val evidentiaryGaps: List<String>,
  val rightOfReplyLetter: String
)

class LegalScrubService {

  private val legalScrubSchema = Schema.obj(
    properties = mapOf(
      "defamationRiskLevel" to Schema.string(
        description = "Overall libel/defamation risk level: LOW, MODERATE, HIGH, or CRITICAL"
      ),
      "overallAssessment" to Schema.string(
        description = "Concise editorial counsel summary of defamation exposure and publication readiness"
      ),
      "flaggedStatements" to Schema.array(
        items = Schema.obj(
          properties = mapOf(
            "phrase" to Schema.string(description = "Exact risky or unhedged excerpt from the draft"),
            "legalRiskReason" to Schema.string(description = "Why this phrasing creates defamation or actual-malice exposure"),
            "saferHedgedPhrasing" to Schema.string(description = "Legally defensible replacement attributed to verified records")
          )
        ),
        description = "List of unhedged factual assertions or potentially defamatory phrases"
      ),
      "devilsAdvocateChallenges" to Schema.array(
        items = Schema.string(),
        description = "Sharp counter-arguments opposing counsel would raise to challenge credibility or causation"
      ),
      "evidentiaryGaps" to Schema.array(
        items = Schema.string(),
        description = "Missing primary corroboration, attribution links, or verification records needed before publication"
      ),
      "rightOfReplyLetter" to Schema.string(
        description = "Formal Right-of-Reply notice listing specific factual propositions and response deadline"
      )
    )
  )

  private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = legalScrubSchema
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

  suspend fun analyzeDraftAndGenerateReply(
    headline: String,
    storyDraft: String,
    subjectEntity: String,
    responseDeadline: String,
    caseContext: String
  ): LegalScrubResult {
    require(storyDraft.isNotBlank()) { "Story draft cannot be empty." }

    val prompt = """
      You are a First Amendment media law counsel and senior investigative editor performing a pre-publication legal scrub.
      Evaluate the following draft excerpt for libel, defamation per se, false light, unattributed accusations, and evidentiary gaps.

      HEADLINE: "$headline"
      CASE CONTEXT: "$caseContext"
      NAMED SUBJECT / AGENCY FOR RIGHT-OF-REPLY: "${subjectEntity.ifBlank { "Subject / Public Agency" }}"
      RIGHT-OF-REPLY DEADLINE: "${responseDeadline.ifBlank { "48 hours from receipt" }}"

      DRAFT EXCERPT:
      $storyDraft

      Requirements:
      1. Set defamationRiskLevel to LOW, MODERATE, HIGH, or CRITICAL.
      2. For every unhedged assertion, legal conclusion, or implied criminal/corrupt act in the text, return an entry in flaggedStatements quoting the exact substring in "phrase" when possible, explaining the defamation risk, and giving a safer attributed alternative in "saferHedgedPhrasing".
      3. Provide pointed devilsAdvocateChallenges tailored specifically to the claims and evidence in this draft.
      4. List concrete evidentiaryGaps that would defeat a motion to dismiss or actual-malice challenge.
      5. Draft a formal, neutral, professionally worded rightOfReplyLetter addressed to the named subject/agency detailing each specific factual allegation we intend to publish and inviting comment by the deadline.
    """.trimIndent()

    return try {
      val jsonString = runWithFallback { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          buffer.append(chunk.text.orEmpty())
        }
        buffer.toString()
      }

      if (jsonString.isBlank()) {
        throw IllegalStateException("AI legal scrub returned an empty response.")
      }

      val root = JSONObject(jsonString)
      val riskLevel = root.optString("defamationRiskLevel", "MODERATE").uppercase()
      val assessment = root.optString("overallAssessment", "Legal scrub completed.")
      val replyLetter = root.optString("rightOfReplyLetter", "")

      val flagged = mutableListOf<FlaggedPhrase>()
      root.optJSONArray("flaggedStatements")?.let { arr ->
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val phrase = obj.optString("phrase")
          val reason = obj.optString("legalRiskReason")
          val safer = obj.optString("saferHedgedPhrasing")
          if (phrase.isNotBlank() || reason.isNotBlank()) {
            flagged.add(FlaggedPhrase(phrase = phrase, legalRiskReason = reason, saferHedgedPhrasing = safer))
          }
        }
      }

      val challenges = mutableListOf<String>()
      root.optJSONArray("devilsAdvocateChallenges")?.let { arr ->
        for (i in 0 until arr.length()) {
          arr.optString(i).takeIf { it.isNotBlank() }?.let { challenges.add(it) }
        }
      }

      val gaps = mutableListOf<String>()
      root.optJSONArray("evidentiaryGaps")?.let { arr ->
        for (i in 0 until arr.length()) {
          arr.optString(i).takeIf { it.isNotBlank() }?.let { gaps.add(it) }
        }
      }

      LegalScrubResult(
        defamationRiskLevel = riskLevel,
        overallAssessment = assessment,
        flaggedStatements = flagged,
        devilsAdvocateChallenges = challenges,
        evidentiaryGaps = gaps,
        rightOfReplyLetter = replyLetter
      )
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Legal scrub timed out", e)
      throw IllegalStateException("Legal scrub timed out. Please retry.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Legal scrub failed", e)
      throw e
    }
  }
}
