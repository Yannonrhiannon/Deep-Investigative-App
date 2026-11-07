package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import com.example.crypto.VaultSecurityState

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

  var draftText by remember(audit) { mutableStateOf(audit.storyDraft) }
  var ruleOfTwo by remember(audit) { mutableStateOf(audit.ruleOfTwoSourcesVerified) }
  var primaryDocs by remember(audit) { mutableStateOf(audit.primaryDocsSecured) }
  var rightOfReply by remember(audit) { mutableStateOf(audit.rightOfReplySent) }
  var rightOfReplyDeadline by remember(audit) { mutableStateOf(audit.rightOfReplyDeadline) }
  var legalCleared by remember(audit) { mutableStateOf(audit.legalCouncilCleared) }

  // Simple automated libel / assertion scanner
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
              text = "Defamation shield • Corroboration verification • Right-of-reply",
              fontSize = 11.sp,
              color = CryptCyan
            )
          }
        }
      }
    }

    // Story Draft Editor / Analyzer
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = NoirSurface),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = "DRAFT ARTICLE EXCERPT FOR SCRUB:",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = CryptCyan,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(8.dp))
          OutlinedTextField(
            value = draftText,
            onValueChange = { draftText = it },
            modifier = Modifier
              .fillMaxWidth()
              .height(140.dp)
              .testTag("scrub_draft_input")
          )

          Spacer(modifier = Modifier.height(10.dp))

          // Defamation Risk Indicator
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
                  text = "Unhedged assertion detected: [${detectedRisks.joinToString(", ")}]. Recommend safer evidentiary phrasing (e.g., 'records allege', 'intake slips indicate').",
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
                text = "No high-risk defamatory buzzwords detected in current excerpt.",
                color = ShieldGreen,
                fontSize = 11.sp
              )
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
                  storyDraft = draftText,
                  ruleOfTwoSourcesVerified = ruleOfTwo,
                  primaryDocsSecured = primaryDocs,
                  rightOfReplySent = rightOfReply,
                  defamatoryWordingAuditPassed = detectedRisks.isEmpty(),
                  legalCouncilCleared = legalCleared
                )
              )
            },
            modifier = Modifier.fillMaxWidth().testTag("save_scrub_audit_button"),
            colors = ButtonDefaults.buttonColors(containerColor = CryptCyan, contentColor = Color(0xFF002229))
          ) {
            Text("UPDATE PRE-PUBLICATION SCRUB STATUS", fontWeight = FontWeight.Bold, fontSize = 11.sp)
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
              text = "DEVIL'S ADVOCATE STRESS-TEST QUESTIONS:",
              fontFamily = FontFamily.Monospace,
              fontSize = 10.sp,
              color = InvestigativeAmber,
              fontWeight = FontWeight.Bold
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "1. 'Could the $2.45M wire transfer be an innocent commercial vendor payment for unrelated logistics services?'\n→ Counter-defense: Compare transfer timestamp with official city council tender voting records.\n\n2. 'Could the 3,820 ppt water test be an anomalous field calibration error?'\n→ Counter-defense: Corroborate with secondary intake log from Station #3 taken simultaneously.\n\n3. 'Does the whistleblower have an active wrongful termination lawsuit?'\n→ Counter-defense: Must disclose employment dispute context in paragraph 8 to preempt defense attacks.",
            fontSize = 11.sp,
            color = NoirTextSecondary,
            lineHeight = 16.sp
          )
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
