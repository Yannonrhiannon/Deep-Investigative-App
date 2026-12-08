package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.LegalScrubResult
import com.example.ai.LegalScrubService
import com.example.crypto.VaultSecurityState
import com.example.data.PrePublicationAudit
import com.example.data.VeritasRepository
import com.example.ui.theme.BurnRed
import com.example.ui.theme.CipherMonospaceBg
import com.example.ui.theme.CryptCyan
import com.example.ui.theme.InvestigativeAmber
import com.example.ui.theme.InvestigativeGold
import com.example.ui.theme.NoirBackground
import com.example.ui.theme.NoirBorder
import com.example.ui.theme.NoirSurface
import com.example.ui.theme.NoirSurfaceElevated
import com.example.ui.theme.NoirTextMuted
import com.example.ui.theme.NoirTextPrimary
import com.example.ui.theme.NoirTextSecondary
import com.example.ui.theme.ShieldGreen
import kotlinx.coroutines.launch

@Composable
fun PrePubScrubScreen(
  repository: VeritasRepository,
  securityState: VaultSecurityState,
  modifier: Modifier = Modifier
) {
  var selectedTab by remember { mutableStateOf(0) } // 0: Editorial Audit, 1: AI Fact-Check & Encrypted Notes

  Column(modifier = modifier.fillMaxSize().background(NoirBackground)) {
    TabRow(
      selectedTabIndex = selectedTab,
      containerColor = NoirSurface,
      contentColor = CryptCyan,
      divider = {}
    ) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text("LEGAL SCRUB", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = { Text("AI FACT-CHECK (GEMINI)", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
      )
    }

    if (selectedTab == 1) {
      ResearchNotesFactCheckScreen(securityState = securityState)
    } else {
      EditorialAuditView(repository = repository)
    }
  }
}

@Composable
fun EditorialAuditView(
  repository: VeritasRepository,
  modifier: Modifier = Modifier
) {
  val audits by repository.prePubAudits.collectAsState()
  val cases by repository.cases.collectAsState()
  val audit = audits.firstOrNull() ?: PrePublicationAudit(
    id = "audit-default",
    caseId = "case-waterways",
    headline = "Investigative Probe Draft",
    storyDraft = "Enter draft excerpt to test defamation risks and evidentiary corroboration...",
    ruleOfTwoSourcesVerified = false,
    rightOfReplySent = false,
    rightOfReplyDeadline = "Pending",
    defamatoryWordingAuditPassed = false,
    primaryDocsSecured = false,
    legalCouncilCleared = false,
    auditNotes = "Draft review in progress."
  )

  val linkedCase = cases.find { it.id == audit.caseId } ?: cases.firstOrNull()
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val coroutineScope = rememberCoroutineScope()
  val scrubService = remember { LegalScrubService() }

  var headlineText by remember(audit) { mutableStateOf(audit.headline) }
  var draftText by remember(audit) { mutableStateOf(audit.storyDraft) }
  var subjectEntity by remember(audit) { mutableStateOf("Environmental Division Director / Named Officials") }
  var rightOfReplyDeadline by remember(audit) { mutableStateOf(audit.rightOfReplyDeadline) }
  var ruleOfTwo by remember(audit) { mutableStateOf(audit.ruleOfTwoSourcesVerified) }
  var primaryDocs by remember(audit) { mutableStateOf(audit.primaryDocsSecured) }
  var rightOfReply by remember(audit) { mutableStateOf(audit.rightOfReplySent) }
  var legalCleared by remember(audit) { mutableStateOf(audit.legalCouncilCleared) }

  var isScrubbing by remember { mutableStateOf(false) }
  var scrubError by remember { mutableStateOf<String?>(null) }
  var aiResult by remember { mutableStateOf<LegalScrubResult?>(null) }
  var copiedReply by remember { mutableStateOf(false) }
  var statusSavedMsg by remember { mutableStateOf<String?>(null) }

  // Baseline keyword scanner for instant offline feedback
  val riskyWords = listOf("embezzled", "stole", "corrupt", "bribed", "fraudulent", "criminal", "liar", "colluded")
  val detectedRisks = riskyWords.filter { draftText.contains(it, ignoreCase = true) }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(NoirBackground)
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = NoirSurface),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(Icons.Default.Gavel, contentDescription = null, tint = InvestigativeGold, modifier = Modifier.size(28.dp))
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = "PRE-PUBLICATION LEGAL & FACT SCRUB",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = NoirTextPrimary,
              letterSpacing = 1.sp
            )
            Text(
              text = "Gemini Legal Counsel • Defamation shield • Right-of-reply",
              fontSize = 11.sp,
              color = CryptCyan
            )
          }
        }
      }
    }

    // Story Draft Editor / AI Legal Analyzer
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = NoirSurface),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = "HEADLINE & RIGHT-OF-REPLY TARGET:",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = CryptCyan,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(6.dp))
          OutlinedTextField(
            value = headlineText,
            onValueChange = { headlineText = it },
            label = { Text("Headline") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("scrub_headline_input")
          )
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = subjectEntity,
              onValueChange = { subjectEntity = it },
              label = { Text("Subject / Agency") },
              singleLine = true,
              modifier = Modifier.weight(1.4f).testTag("scrub_subject_input")
            )
            OutlinedTextField(
              value = rightOfReplyDeadline,
              onValueChange = { rightOfReplyDeadline = it },
              label = { Text("Deadline") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("scrub_deadline_input")
            )
          }

          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "DRAFT ARTICLE EXCERPT FOR SCRUB:",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = CryptCyan,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(6.dp))
          OutlinedTextField(
            value = draftText,
            onValueChange = { draftText = it },
            modifier = Modifier
              .fillMaxWidth()
              .height(140.dp)
              .testTag("scrub_draft_input")
          )

          Spacer(modifier = Modifier.height(10.dp))

          // Baseline Defamation Risk Indicator
          if (detectedRisks.isNotEmpty()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .background(BurnRed.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                .border(1.dp, BurnRed.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .padding(10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.Warning, contentDescription = null, tint = BurnRed, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                  text = "DEFAMATION SHIELD WARNING",
                  color = BurnRed,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "Unhedged assertion detected: [${detectedRisks.joinToString(", ")}]. Recommend safer evidentiary phrasing.",
                  color = NoirTextPrimary,
                  fontSize = 11.sp,
                  lineHeight = 15.sp
                )
              }
            }
          } else {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .background(ShieldGreen.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                .padding(10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ShieldGreen, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Baseline keyword check passed; run AI Legal Scrub for full libel & nuance analysis.",
                color = ShieldGreen,
                fontSize = 11.sp
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          Button(
            onClick = {
              isScrubbing = true
              scrubError = null
              copiedReply = false
              coroutineScope.launch {
                try {
                  val caseSummary = linkedCase?.let { "${it.title}: ${it.summary}" } ?: audit.auditNotes
                  val res = scrubService.analyzeDraftAndGenerateReply(
                    headline = headlineText,
                    storyDraft = draftText,
                    subjectEntity = subjectEntity,
                    responseDeadline = rightOfReplyDeadline,
                    caseContext = caseSummary
                  )
                  aiResult = res
                } catch (e: Exception) {
                  scrubError = e.localizedMessage ?: "AI Legal Scrub failed. Please verify connectivity and retry."
                } finally {
                  isScrubbing = false
                }
              }
            },
            enabled = !isScrubbing && draftText.isNotBlank(),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("run_ai_legal_scrub_button"),
            colors = ButtonDefaults.buttonColors(
              containerColor = InvestigativeGold,
              contentColor = Color(0xFF1F1600)
            )
          ) {
            if (isScrubbing) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = Color(0xFF1F1600),
                strokeWidth = 2.dp
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("ANALYZING LIBEL EXPOSURE & REPLY...", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            } else {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("RUN AI LEGAL SCRUB & RIGHT-OF-REPLY", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
          }

          if (scrubError != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .background(BurnRed.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                .border(1.dp, BurnRed.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                .padding(10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = BurnRed, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(text = scrubError ?: "", fontSize = 11.sp, color = BurnRed)
            }
          }
        }
      }
    }

    // AI Legal Scrub Results & Flagged Phrases
    if (aiResult != null) {
      val res = aiResult!!
      val riskColor = when (res.defamationRiskLevel) {
        "LOW" -> ShieldGreen
        "MODERATE" -> InvestigativeAmber
        else -> BurnRed
      }

      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = NoirSurface),
          shape = RoundedCornerShape(10.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, riskColor.copy(alpha = 0.5f))
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "GEMINI COUNSEL DEFAMATION AUDIT",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = CryptCyan
              )
              Box(
                modifier = Modifier
                  .background(riskColor.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                  .border(1.dp, riskColor.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                  .padding(horizontal = 8.dp, vertical = 3.dp)
              ) {
                Text(
                  text = "RISK: ${res.defamationRiskLevel}",
                  fontFamily = FontFamily.Monospace,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  color = riskColor
                )
              }
            }

            Text(
              text = res.overallAssessment,
              fontSize = 12.sp,
              color = NoirTextPrimary,
              lineHeight = 17.sp
            )

            if (res.flaggedStatements.isNotEmpty()) {
              Text(
                text = "FLAGGED PHRASES & SAFER HEDGING (${res.flaggedStatements.size}):",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = InvestigativeAmber
              )
              res.flaggedStatements.forEachIndexed { idx, flagged ->
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .background(CipherMonospaceBg, RoundedCornerShape(8.dp))
                    .border(1.dp, NoirBorder, RoundedCornerShape(8.dp))
                    .padding(10.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                  if (flagged.phrase.isNotBlank()) {
                    Text(
                      text = "\"${flagged.phrase}\"",
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      color = BurnRed
                    )
                  }
                  Text(
                    text = flagged.legalRiskReason,
                    fontSize = 11.sp,
                    color = NoirTextSecondary,
                    lineHeight = 15.sp
                  )
                  if (flagged.saferHedgedPhrasing.isNotBlank()) {
                    Text(
                      text = "Recommended: \"${flagged.saferHedgedPhrasing}\"",
                      fontSize = 11.sp,
                      color = ShieldGreen,
                      lineHeight = 15.sp
                    )
                    if (flagged.phrase.isNotBlank() && draftText.contains(flagged.phrase, ignoreCase = true)) {
                      OutlinedButton(
                        onClick = {
                          draftText = draftText.replace(flagged.phrase, flagged.saferHedgedPhrasing, ignoreCase = true)
                        },
                        modifier = Modifier
                          .padding(top = 4.dp)
                          .heightIn(min = 48.dp)
                          .testTag("apply_hedge_button_$idx")
                      ) {
                        Text("APPLY SAFER PHRASING", fontSize = 10.sp, color = ShieldGreen, fontWeight = FontWeight.Bold)
                      }
                    }
                  }
                }
              }
            }

            if (res.evidentiaryGaps.isNotEmpty()) {
              Text(
                text = "EVIDENTIARY GAPS TO CLOSE BEFORE PRESS:",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = CryptCyan
              )
              res.evidentiaryGaps.forEach { gap ->
                Text(
                  text = "• $gap",
                  fontSize = 11.sp,
                  color = NoirTextSecondary,
                  lineHeight = 15.sp
                )
              }
            }
          }
        }
      }

      // Formal Right-of-Reply Letter Card
      if (res.rightOfReplyLetter.isNotBlank()) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NoirSurface),
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, CryptCyan.copy(alpha = 0.4f))
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.MarkEmailRead, contentDescription = null, tint = CryptCyan, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "GENERATED RIGHT-OF-REPLY NOTICE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = CryptCyan
                  )
                }

                Row {
                  IconButton(
                    onClick = {
                      clipboard.setText(AnnotatedString(res.rightOfReplyLetter))
                      copiedReply = true
                    },
                    modifier = Modifier.testTag("copy_right_of_reply_button")
                  ) {
                    Icon(
                      Icons.Default.ContentCopy,
                      contentDescription = "Copy Right-of-Reply Notice",
                      tint = if (copiedReply) ShieldGreen else NoirTextSecondary
                    )
                  }
                  IconButton(
                    onClick = {
                      val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Request for Comment: $headlineText")
                        putExtra(Intent.EXTRA_TEXT, res.rightOfReplyLetter)
                      }
                      context.startActivity(Intent.createChooser(sendIntent, "Serve Right-of-Reply Notice"))
                      rightOfReply = true
                      repository.savePrePubAudit(
                        audit.copy(
                          headline = headlineText,
                          storyDraft = draftText,
                          ruleOfTwoSourcesVerified = ruleOfTwo,
                          primaryDocsSecured = primaryDocs,
                          rightOfReplySent = true,
                          rightOfReplyDeadline = rightOfReplyDeadline,
                          defamatoryWordingAuditPassed = detectedRisks.isEmpty(),
                          legalCouncilCleared = legalCleared
                        )
                      )
                    },
                    modifier = Modifier.testTag("share_right_of_reply_button")
                  ) {
                    Icon(
                      Icons.Default.Share,
                      contentDescription = "Serve & Share Right-of-Reply Notice",
                      tint = InvestigativeGold
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(8.dp))

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(CipherMonospaceBg, RoundedCornerShape(8.dp))
                  .border(1.dp, NoirBorder, RoundedCornerShape(8.dp))
                  .padding(10.dp)
              ) {
                Text(
                  text = res.rightOfReplyLetter,
                  fontFamily = FontFamily.Monospace,
                  fontSize = 11.sp,
                  color = NoirTextPrimary,
                  lineHeight = 16.sp
                )
              }
            }
          }
        }
      }
    }

    // Critical Pre-Publication Checklist
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = NoirSurface),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = "EVIDENTIARY INTEGRITY CHECKLIST",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = InvestigativeGold,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(10.dp))

          ChecklistItem(
            title = "Rule of 2 Independent Sources Verified",
            description = "At least two independent persons with direct knowledge corroborate every factual assertion.",
            checked = ruleOfTwo,
            onCheckedChange = { ruleOfTwo = it }
          )

          Spacer(modifier = Modifier.height(8.dp))

          ChecklistItem(
            title = "Primary Documents Secured in AES-256 Vault",
            description = "Physical chain of custody, unredacted memos, and SHA-256 verified files locked in storage.",
            checked = primaryDocs,
            onCheckedChange = { primaryDocs = it }
          )

          Spacer(modifier = Modifier.height(8.dp))

          ChecklistItem(
            title = "Right of Reply Formally Served",
            description = "All named subjects and agencies received specific factual queries with adequate response window ($rightOfReplyDeadline).",
            checked = rightOfReply,
            onCheckedChange = { rightOfReply = it }
          )

          Spacer(modifier = Modifier.height(8.dp))

          ChecklistItem(
            title = "Counsel / Editorial Pre-Publication Clearance",
            description = "Legal scrub completed against jurisdiction libel standards (actual malice / negligence).",
            checked = legalCleared,
            onCheckedChange = { legalCleared = it }
          )

          Spacer(modifier = Modifier.height(14.dp))

          Button(
            onClick = {
              repository.savePrePubAudit(
                audit.copy(
                  headline = headlineText,
                  storyDraft = draftText,
                  ruleOfTwoSourcesVerified = ruleOfTwo,
                  primaryDocsSecured = primaryDocs,
                  rightOfReplySent = rightOfReply,
                  rightOfReplyDeadline = rightOfReplyDeadline,
                  defamatoryWordingAuditPassed = detectedRisks.isEmpty() && (aiResult?.defamationRiskLevel in listOf(null, "LOW", "MODERATE")),
                  legalCouncilCleared = legalCleared
                )
              )
              statusSavedMsg = "Pre-publication audit encrypted & persisted."
            },
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("save_scrub_audit_button"),
            colors = ButtonDefaults.buttonColors(containerColor = CryptCyan, contentColor = Color(0xFF002229))
          ) {
            Text("UPDATE PRE-PUBLICATION SCRUB STATUS", fontWeight = FontWeight.Bold, fontSize = 11.sp)
          }

          if (statusSavedMsg != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = statusSavedMsg!!,
              fontSize = 11.sp,
              fontFamily = FontFamily.Monospace,
              color = ShieldGreen
            )
          }
        }
      }
    }

    // Devil's Advocate Stress-Testing Sounding Board
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CipherMonospaceBg),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Psychology, contentDescription = null, tint = InvestigativeAmber, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (aiResult != null) "DEVIL'S ADVOCATE CROSS-CHALLENGES (AI):" else "DEVIL'S ADVOCATE STRESS-TEST QUESTIONS:",
              fontFamily = FontFamily.Monospace,
              fontSize = 10.sp,
              color = InvestigativeAmber,
              fontWeight = FontWeight.Bold
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          val challenges = aiResult?.devilsAdvocateChallenges
          if (!challenges.isNullOrEmpty()) {
            challenges.forEachIndexed { idx, challenge ->
              Text(
                text = "${idx + 1}. $challenge",
                fontSize = 11.sp,
                color = NoirTextSecondary,
                lineHeight = 16.sp,
                modifier = Modifier.padding(bottom = 6.dp)
              )
            }
          } else {
            Text(
              text = "Run 'AI Legal Scrub & Right-of-Reply' above to generate adversarial counter-challenges specific to your current draft and evidence.",
              fontSize = 11.sp,
              color = NoirTextSecondary,
              lineHeight = 16.sp
            )
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(60.dp)) }
  }
}

@Composable
fun ChecklistItem(
  title: String,
  description: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(NoirSurfaceElevated, RoundedCornerShape(8.dp))
      .clickable { onCheckedChange(!checked) }
      .padding(10.dp),
    verticalAlignment = Alignment.Top
  ) {
    Checkbox(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = CheckboxDefaults.colors(checkedColor = ShieldGreen)
    )
    Spacer(modifier = Modifier.width(6.dp))
    Column {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Bold,
        color = if (checked) ShieldGreen else NoirTextPrimary
      )
      Text(
        text = description,
        fontSize = 11.sp,
        color = NoirTextMuted,
        lineHeight = 15.sp
      )
    }
  }
}
