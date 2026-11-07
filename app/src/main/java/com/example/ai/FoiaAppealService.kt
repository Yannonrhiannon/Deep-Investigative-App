package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FoiaAppealService"

data class FoiaAppealResult(
  val trackingNumber: String,
  val agencyName: String,
  val appealLetterText: String,
  val statutoryGrounds: List<String>,
  val citedPrecedents: List<String>,
  val administrativeDeadlines: String
)

class FoiaAppealService {
  private val model by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.8-flash",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
      }
    )
  }

  suspend fun analyzeRedactionsAndGenerateAppeal(
    agencyName: String,
    trackingNumber: String,
    recordsSubject: String,
    redactionContext: String,
    citedExemptions: String
  ): FoiaAppealResult {
    val prompt = """
      You are an expert Freedom of Information Act (FOIA) attorney and investigative journalism legal specialist.
      Analyze the following agency redactions / withholding and draft a comprehensive, legally binding administrative appeal letter:

      AGENCY: $agencyName
      TRACKING NUMBER: $trackingNumber
      SUBJECT: $recordsSubject
      REDACTION NATURE: $redactionContext
      EXEMPTIONS CITED BY AGENCY: $citedExemptions

      Draft a formal Administrative Appeal letter under 5 U.S.C. § 552(a)(6)(A)(i).
      Specifically invoke:
      1. The Foreseeable Harm Standard under the FOIA Improvement Act of 2016 (5 U.S.C. § 552(a)(8)(A)) requiring the agency to demonstrate distinct, non-speculative foreseeable harm.
      2. Requirement for reasonably segregable portions (5 U.S.C. § 552(b)).
      3. Demand for a detailed Vaughn Index itemizing the legal justification for every individual blackout.
      4. Relevant Supreme Court and Circuit precedent (e.g. FMI v. Argus Leader, Vaughn v. Rosen, Mead Data Central).

      Return ONLY a JSON object:
      {
        "appealLetterText": "<Complete, formal legal appeal letter with salutation, statutory arguments, and demand for records>",
        "statutoryGrounds": ["<Ground 1>", "<Ground 2>"],
        "citedPrecedents": ["<Case 1>", "<Case 2>"],
        "administrativeDeadlines": "Agency must respond to this administrative appeal within 20 business days pursuant to 5 U.S.C. § 552(a)(6)(A)(ii)."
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
      val letter = root.optString("appealLetterText", "Formal FOIA Appeal Letter generated.")
      val deadline = root.optString("administrativeDeadlines", "20 business day statutory appellate review.")

      val grounds = mutableListOf<String>()
      root.optJSONArray("statutoryGrounds")?.let { arr ->
        for (i in 0 until arr.length()) grounds.add(arr.optString(i))
      }

      val precedents = mutableListOf<String>()
      root.optJSONArray("citedPrecedents")?.let { arr ->
        for (i in 0 until arr.length()) precedents.add(arr.optString(i))
      }

      FoiaAppealResult(
        trackingNumber = trackingNumber,
        agencyName = agencyName,
        appealLetterText = letter,
        statutoryGrounds = grounds,
        citedPrecedents = precedents,
        administrativeDeadlines = deadline
      )
    } catch (e: TimeoutCancellationException) {
      Log.e(TAG, "Appeal generation timed out", e)
      throw IllegalStateException("Appeal generation timed out. Please retry.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "FOIA appeal generation failed", e)
      throw e
    }
  }
}
