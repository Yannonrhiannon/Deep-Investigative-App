package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.CloudSync
import com.example.ai.FactCheckService
import com.example.ai.FactCheckUiState
import com.example.ai.FactCheckVerdict
import com.example.auth.AuthManager
import com.example.crypto.VaultSecurityState
import com.example.data.notes.DecryptedResearchNote
import com.example.data.notes.ResearchNotesSyncRepository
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
fun ResearchNotesFactCheckScreen(
  securityState: VaultSecurityState,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val masterKey = securityState.getActiveMasterKey()

  val authManager = remember { AuthManager(context) }
  val currentUser by authManager.currentUser.collectAsState()
  val repository = remember { ResearchNotesSyncRepository.create(context) }
  val factCheckService = remember { FactCheckService() }
  var syncStatusBanner by remember { mutableStateOf<String?>(null) }

  // Initial seed note in Room if empty
  LaunchedEffect(masterKey) {
    if (masterKey != null) {
      repository.ensureInitialSeedNote(
        projectId = "probe-offshore",
        title = "Waterfront Tender & Wire Routing Memo",
        content = "Confidential whistleblower report asserts that Mayor Vance personally approved a $2.45M payment to Blue Harbor Investments without commission tender review. Escrow records show funds were routed through Zurich correspondent account #90412. The public works department claimed PFAS test levels at Riverbend station were completely normal and zero contaminants exceeded federal limits.",
        tags = listOf("Corruption", "Wire-Transfer", "PFAS"),
        masterKey = masterKey
      )
    }
  }

  // Real-time Firestore cloud notes sync when authenticated
  LaunchedEffect(currentUser?.uid, masterKey) {
    val uid = currentUser?.uid
    if (!uid.isNullOrBlank() && masterKey != null) {
      repository.observeCloudNotes("probe-offshore", uid).collect { result ->
        result.onFailure { err ->
          syncStatusBanner = "Cloud listener: ${err.localizedMessage ?: "offline"}"
        }
      }
    }
  }

  val notes by repository.observeDecryptedNotes("probe-offshore", masterKey).collectAsState(initial = emptyList())
  var activeNote by remember(notes) { mutableStateOf(notes.firstOrNull()) }

  var selectedClaim by remember {
    mutableStateOf("Mayor Vance personally approved a $2.45M payment to Blue Harbor Investments without commission tender review.")
  }

  var factCheckState by remember { mutableStateOf<FactCheckUiState>(FactCheckUiState.Idle) }
  var showNewNoteDialog by remember { mutableStateOf(false) }

  // Suspicious claims extracted from investigative note
  val suspiciousClaims = listOf(
    "Mayor Vance personally approved a $2.45M payment to Blue Harbor Investments without commission tender review.",
    "Escrow records show funds were routed through Zurich correspondent account #90412.",
    "PFAS test levels at Riverbend station were completely normal and zero contaminants exceeded federal limits."
  )

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(NoirBackground)
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Security & Room Encryption Status Header
    item {
      Card(
        modifier = Modifier.fillMaxWidth().testTag("room_encryption_banner"),
        colors = CardDefaults.cardColors(containerColor = NoirSurface),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
              imageVector = Icons.Default.EnhancedEncryption,
              contentDescription = null,
              tint = ShieldGreen,
              modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "LOCAL ROOM ENCRYPTION AT REST",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = ShieldGreen,
                letterSpacing = 1.sp
              )
              Text(
                text = syncStatusBanner
                  ?: if (currentUser != null) "AES-256-GCM SQLite + Firestore Cloud Sync Active"
                  else "Notes stored as AES-256-GCM ciphertext in SQLite",
                fontSize = 11.sp,
                color = NoirTextSecondary
              )
            }
          }

          if (currentUser != null) {
            IconButton(
              onClick = {
                val uid = currentUser?.uid
                if (!uid.isNullOrBlank()) {
                  coroutineScope.launch {
                    val res = repository.syncPendingAndPullFromCloud("probe-offshore", uid)
                    syncStatusBanner = res.fold(
                      onSuccess = { "Synced ${it.uploadedCount} up, ${it.pulledCount} pulled" },
                      onFailure = { "Sync error: ${it.localizedMessage}" }
                    )
                  }
                }
              },
              modifier = Modifier.size(36.dp).testTag("sync_encrypted_notes_button")
            ) {
              Icon(Icons.Default.CloudSync, contentDescription = "Sync Encrypted Notes", tint = ShieldGreen)
            }
          }

          IconButton(
            onClick = { showNewNoteDialog = true },
            modifier = Modifier.size(36.dp).testTag("add_encrypted_note_button")
          ) {
            Icon(Icons.Default.Add, contentDescription = "Add Encrypted Note", tint = CryptCyan)
          }
        }
      }
    }

    // Active Note with Suspicious Claims Highlighter
    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = NoirSurface),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Description, contentDescription = null, tint = InvestigativeGold, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = activeNote?.title ?: "Research Notes Dossier",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = NoirTextPrimary
              )
            }

            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(CipherMonospaceBg)
                .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                text = "ENCRYPTED ROOM RECORD",
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                color = CryptCyan,
                fontWeight = FontWeight.Bold
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Highlighted research text
          val noteContent = activeNote?.content ?: ""
          val highlightedText = buildAnnotatedString {
            append(noteContent)
            // Highlight detected suspicious claims
            suspiciousClaims.forEach { claim ->
              val startIndex = noteContent.indexOf(claim)
              if (startIndex >= 0) {
                addStyle(
                  style = SpanStyle(
                    color = InvestigativeGold,
                    background = InvestigativeGold.copy(alpha = 0.15f),
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = TextDecoration.Underline
                  ),
                  start = startIndex,
                  end = startIndex + claim.length
                )
              }
            }
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(NoirSurfaceElevated, RoundedCornerShape(8.dp))
              .border(1.dp, NoirBorder, RoundedCornerShape(8.dp))
              .padding(12.dp)
          ) {
            Text(
              text = highlightedText,
              style = MaterialTheme.typography.bodyMedium,
              color = NoirTextPrimary,
              lineHeight = 20.sp
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Selectable Suspicious Claim Chips
          Text(
            text = "DETECTED SUSPICIOUS ASSERTIONS (TAP TO SELECT):",
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            color = InvestigativeAmber,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
          )
          Spacer(modifier = Modifier.height(8.dp))

          suspiciousClaims.forEach { claim ->
            val isSelected = selectedClaim == claim
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 3.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isSelected) CryptCyan.copy(alpha = 0.2f) else CipherMonospaceBg)
                .border(1.dp, if (isSelected) CryptCyan else NoirBorder, RoundedCornerShape(6.dp))
                .clickable { selectedClaim = claim }
                .padding(10.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.Warning,
                  contentDescription = null,
                  tint = if (isSelected) CryptCyan else InvestigativeGold,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = claim,
                  fontSize = 11.sp,
                  color = if (isSelected) NoirTextPrimary else NoirTextSecondary,
                  lineHeight = 15.sp
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Custom Claim Input Field
          OutlinedTextField(
            value = selectedClaim,
            onValueChange = { selectedClaim = it },
            label = { Text("Selected Claim for Fact-Check Verification") },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("selected_claim_input")
          )

          Spacer(modifier = Modifier.height(14.dp))

          // Fact-Check Button (Sends to Gemini API)
          Button(
            onClick = {
              if (selectedClaim.isNotBlank()) {
                coroutineScope.launch {
                  factCheckState = FactCheckUiState.Loading
                  try {
                    val verdict = factCheckService.factCheckClaim(
                      claim = selectedClaim,
                      surroundingContext = activeNote?.content ?: ""
                    )
                    factCheckState = FactCheckUiState.Success(verdict)
                  } catch (e: Exception) {
                    factCheckState = FactCheckUiState.Error(e.localizedMessage ?: "Verification failed.")
                  }
                }
              }
            },
            enabled = factCheckState !is FactCheckUiState.Loading && selectedClaim.isNotBlank(),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("fact_check_button"),
            colors = ButtonDefaults.buttonColors(
              containerColor = CryptCyan,
              contentColor = Color(0xFF002229)
            ),
            shape = RoundedCornerShape(10.dp)
          ) {
            if (factCheckState is FactCheckUiState.Loading) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color(0xFF002229),
                strokeWidth = 2.dp
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text("VERIFYING WITH GEMINI 3.8 FLASH...", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            } else {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("FACT-CHECK CLAIM WITH GEMINI API", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
          }
        }
      }
    }

    // Fact-Check Result Verification Card
    item {
      when (val state = factCheckState) {
        is FactCheckUiState.Loading -> {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NoirSurface),
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text(
                text = "CROSS-REFERENCING TRUSTED PUBLIC RECORDS...",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = CryptCyan
              )
              Spacer(modifier = Modifier.height(8.dp))
              LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = CryptCyan)
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Auditing regulatory dockets, SEC disclosures, EPA laboratory baselines, and legal standards...",
                fontSize = 11.sp,
                color = NoirTextMuted
              )
            }
          }
        }

        is FactCheckUiState.Success -> {
          FactCheckResultCard(verdict = state.verdict)
        }

        is FactCheckUiState.Error -> {
          Card(
            modifier = Modifier.fillMaxWidth().testTag("fact_check_error_card"),
            colors = CardDefaults.cardColors(containerColor = NoirSurface),
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, BurnRed.copy(alpha = 0.5f))
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = BurnRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Verification Error", color = BurnRed, fontWeight = FontWeight.Bold, fontSize = 14.sp)
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(state.message, color = NoirTextSecondary, fontSize = 12.sp)
            }
          }
        }

        FactCheckUiState.Idle -> Unit
      }
    }

    item { Spacer(modifier = Modifier.height(60.dp)) }
  }

  // Add Encrypted Note Dialog
  if (showNewNoteDialog) {
    AddEncryptedNoteDialog(
      onDismiss = { showNewNoteDialog = false },
      onSave = { title, content, tags ->
        if (masterKey != null) {
          coroutineScope.launch {
            repository.saveEncryptedNote(
              projectId = "probe-offshore",
              title = title,
              content = content,
              tags = tags,
              masterKey = masterKey,
              userId = currentUser?.uid
            )
          }
        }
        showNewNoteDialog = false
      }
    )
  }
}

@Composable
fun FactCheckResultCard(verdict: FactCheckVerdict) {
  val clipboard = LocalClipboardManager.current
  var copied by remember { mutableStateOf(false) }

  val (statusColor, statusBg) = when (verdict.status.uppercase()) {
    "VERIFIED" -> Pair(ShieldGreen, Color(0xFF003320))
    "QUESTIONABLE" -> Pair(InvestigativeGold, Color(0xFF332600))
    "DEBUNKED" -> Pair(BurnRed, Color(0xFF33050C))
    else -> Pair(CryptCyan, Color(0xFF002730))
  }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("fact_check_verdict_card"),
    colors = CardDefaults.cardColors(containerColor = NoirSurface),
    shape = RoundedCornerShape(12.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.6f))
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Psychology, contentDescription = null, tint = statusColor, modifier = Modifier.size(22.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "GEMINI FACT-CHECK AUDIT",
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = statusColor
          )
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(statusBg)
            .border(1.dp, statusColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(
            text = verdict.status,
            color = statusColor,
            fontWeight = FontWeight.Black,
            fontSize = 11.sp
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Credibility Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("Evidentiary Credibility Score:", fontSize = 11.sp, color = NoirTextSecondary)
        Text("${verdict.credibilityScore}%", fontWeight = FontWeight.Bold, color = statusColor, fontSize = 12.sp)
      }
      Spacer(modifier = Modifier.height(4.dp))
      LinearProgressIndicator(
        progress = { verdict.credibilityScore / 100f },
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
        color = statusColor,
        trackColor = NoirSurfaceElevated
      )

      Spacer(modifier = Modifier.height(12.dp))

      Text(
        text = "FACTUAL ANALYSIS:",
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        color = CryptCyan,
        fontWeight = FontWeight.Bold
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = verdict.analysis,
        fontSize = 12.sp,
        color = NoirTextPrimary,
        lineHeight = 18.sp
      )

      if (verdict.redFlags.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "IDENTIFIED RED FLAGS:",
          fontSize = 10.sp,
          fontFamily = FontFamily.Monospace,
          color = BurnRed,
          fontWeight = FontWeight.Bold
        )
        verdict.redFlags.forEach { flag ->
          Row(modifier = Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
            Text("• ", color = BurnRed, fontWeight = FontWeight.Bold)
            Text(flag, fontSize = 11.sp, color = NoirTextSecondary, lineHeight = 15.sp)
          }
        }
      }

      if (verdict.corroboratingEvidenceNeeded.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "CORROBORATING PROOF NEEDED:",
          fontSize = 10.sp,
          fontFamily = FontFamily.Monospace,
          color = InvestigativeGold,
          fontWeight = FontWeight.Bold
        )
        verdict.corroboratingEvidenceNeeded.forEach { proof ->
          Row(modifier = Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.Top) {
            Text("✓ ", color = InvestigativeGold, fontWeight = FontWeight.Bold)
            Text(proof, fontSize = 11.sp, color = NoirTextSecondary, lineHeight = 15.sp)
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = "TRUSTED SOURCE GUIDANCE:",
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        color = ShieldGreen,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = verdict.trustedSourceGuidance,
        fontSize = 11.sp,
        color = NoirTextMuted,
        lineHeight = 15.sp
      )

      Spacer(modifier = Modifier.height(12.dp))

      // Libel-Shield Recommendation
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CipherMonospaceBg),
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Column(modifier = Modifier.padding(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Gavel, contentDescription = null, tint = CryptCyan, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("LIBEL-RESISTANT JOURNALISTIC PHRASING:", fontSize = 10.sp, color = CryptCyan, fontWeight = FontWeight.Bold)
            }

            IconButton(
              onClick = {
                clipboard.setText(AnnotatedString(verdict.saferJournalisticPhrasing))
                copied = true
              },
              modifier = Modifier.size(24.dp)
            ) {
              Icon(
                Icons.Default.ContentCopy,
                contentDescription = "Copy Phrasing",
                tint = if (copied) ShieldGreen else NoirTextSecondary,
                modifier = Modifier.size(14.dp)
              )
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "\"${verdict.saferJournalisticPhrasing}\"",
            fontSize = 12.sp,
            color = NoirTextPrimary,
            fontFamily = FontFamily.Serif
          )
        }
      }
    }
  }
}

@Composable
fun AddEncryptedNoteDialog(
  onDismiss: () -> Unit,
  onSave: (String, String, List<String>) -> Unit
) {
  var title by remember { mutableStateOf("") }
  var content by remember { mutableStateOf("") }
  var tags by remember { mutableStateOf("Whistleblower, Lead") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.EnhancedEncryption, contentDescription = null, tint = ShieldGreen)
        Spacer(modifier = Modifier.width(8.dp))
        Text("ENCRYPT RESEARCH NOTE TO ROOM", color = ShieldGreen, fontWeight = FontWeight.Bold, fontSize = 15.sp)
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Note Headline / Topic") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_encrypted_note_title")
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = content,
          onValueChange = { content = it },
          label = { Text("Research Notes & Extracted Claims") },
          placeholder = { Text("Paste confidential meeting notes, extracted figures, or assertions...") },
          modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .testTag("new_encrypted_note_content")
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = tags,
          onValueChange = { tags = it },
          label = { Text("Tags (comma-separated)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.isNotBlank() && content.isNotBlank()) {
            val tagList = tags.split(",").map { it.trim() }.filter { it.isNotBlank() }
            onSave(title, content, tagList)
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = ShieldGreen, contentColor = Color(0xFF002214))
      ) {
        Text("ENCRYPT & PERSIST")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = NoirTextSecondary) }
    },
    containerColor = NoirSurface,
    shape = RoundedCornerShape(16.dp)
  )
}
