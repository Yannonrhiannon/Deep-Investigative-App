package com.example.ui.screens

import android.Manifest
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.EncryptedAudioRecorder
import com.example.audio.EncryptedAudioRecorder
import com.example.audio.EncryptedVoiceMemo
import com.example.audio.InterviewAnalysisResult
import com.example.audio.InterviewAudioService
import com.example.audio.RecordedAudioPayload
import com.example.audio.RecordedAudioPayload
import com.example.crypto.SecureStorageManager
import com.example.crypto.VaultSecurityState
import com.example.data.SensitivityLevel
import com.example.data.VeritasRepository
import com.example.data.WhistleblowerSource
import com.example.ui.components.SensitivityBadge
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
fun SourcesScreen(
  repository: VeritasRepository,
  securityState: VaultSecurityState? = null,
  storageManager: SecureStorageManager? = null,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val effectiveStorageManager = storageManager ?: remember { SecureStorageManager(context) }
  val sources by repository.sources.collectAsState()
  var showAddDialog by remember { mutableStateOf(false) }
  var burnTargetSource by remember { mutableStateOf<WhistleblowerSource?>(null) }
  var inspectingSource by remember { mutableStateOf<WhistleblowerSource?>(null) }
  var debriefTargetSource by remember { mutableStateOf<WhistleblowerSource?>(null) }

  Box(modifier = modifier.fillMaxSize().background(NoirBackground)) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
      // Header Card
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = NoirSurface),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(CryptCyan.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(Icons.Default.Security, contentDescription = null, tint = CryptCyan, modifier = Modifier.size(20.dp))
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "WHISTLEBLOWER PROTECTION LEDGER",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = NoirTextPrimary,
                  letterSpacing = 1.sp
                )
                Text(
                  text = "${sources.size} Active Protected Sources • Air-Gapped Profiles",
                  fontSize = 11.sp,
                  color = ShieldGreen
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Quick Action Banner for Interview Debrief & Voice Forensics
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(NoirSurfaceElevated)
              .border(1.dp, CryptCyan.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
              .clickable {
                debriefTargetSource = sources.firstOrNull()
              }
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Mic, contentDescription = null, tint = CryptCyan, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "INTERVIEW DEBRIEF & VOICE FORENSICS",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = CryptCyan
              )
            }
            Text(
              text = "GEMINI 4 HYDROGEN",
              fontSize = 9.sp,
              fontFamily = FontFamily.Monospace,
              color = InvestigativeGold
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        items(sources) { source ->
          WhistleblowerCard(
            source = source,
            onClick = { inspectingSource = source },
            onDebriefClick = { debriefTargetSource = source },
            onBurnClick = { burnTargetSource = source }
          )
        }
        item { Spacer(modifier = Modifier.height(80.dp)) }
      }
    }

    // Add Source FAB
    FloatingActionButton(
      onClick = { showAddDialog = true },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(20.dp)
        .testTag("add_source_fab"),
      containerColor = InvestigativeGold,
      contentColor = Color(0xFF261900)
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(Icons.Default.Add, contentDescription = "Add Source")
        Spacer(modifier = Modifier.width(6.dp))
        Text("ENROLL SOURCE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
      }
    }
  }

  // Add Source Modal
  if (showAddDialog) {
    AddSourceDialog(
      onDismiss = { showAddDialog = false },
      onSave = { codename, org, clearance, protocol, fingerprint, notes ->
        repository.addSource(codename, org, clearance, protocol, fingerprint, notes)
        showAddDialog = false
      }
    )
  }

  // Interview Debrief & Forensic Interrogation Modal
  debriefTargetSource?.let { src ->
    InterviewDebriefDialog(
      source = src,
      allSources = sources,
      securityState = securityState,
      storageManager = effectiveStorageManager,
      onDismiss = { debriefTargetSource = null }
    )
  }

  // Source Detail Modal
  inspectingSource?.let { src ->
    SourceInspectionDialog(
      source = src,
      onDismiss = { inspectingSource = null },
      onDebrief = {
        inspectingSource = null
        debriefTargetSource = src
      }
    )
  }

  // Emergency Burn Source Dialog
  burnTargetSource?.let { src ->
    AlertDialog(
      onDismissRequest = { burnTargetSource = null },
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = BurnRed)
          Spacer(modifier = Modifier.width(8.dp))
          Text("BURN SOURCE PROTOCOL", color = BurnRed, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
      },
      text = {
        Text(
          text = "Are you sure you want to permanently erase all records, meeting logs, and cryptographic identifiers for '${src.codeName}'? This action cannot be reversed.",
          color = NoirTextSecondary,
          fontSize = 13.sp,
          lineHeight = 18.sp
        )
      },
      confirmButton = {
        Button(
          onClick = {
            repository.burnSource(src.id)
            burnTargetSource = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = BurnRed)
        ) {
          Text("BURN CONTACT NOW")
        }
      },
      dismissButton = {
        TextButton(onClick = { burnTargetSource = null }) {
          Text("Cancel", color = NoirTextPrimary)
        }
      },
      containerColor = NoirSurface,
      shape = RoundedCornerShape(16.dp)
    )
  }
}

@Composable
fun WhistleblowerCard(
  source: WhistleblowerSource,
  onClick: () -> Unit,
  onDebriefClick: () -> Unit,
  onBurnClick: () -> Unit
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("source_card_${source.id}"),
    colors = CardDefaults.cardColors(containerColor = NoirSurface),
    shape = RoundedCornerShape(10.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(NoirSurfaceElevated),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Default.Person, contentDescription = null, tint = InvestigativeGold, modifier = Modifier.size(18.dp))
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = source.codeName,
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Bold,
              color = NoirTextPrimary
            )
            Text(
              text = source.organization,
              fontSize = 11.sp,
              color = NoirTextMuted
            )
          }
        }
        SensitivityBadge(level = source.clearanceLevel)
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = source.notes,
        fontSize = 12.sp,
        color = NoirTextSecondary,
        maxLines = 2
      )

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(4.dp))
              .background(CipherMonospaceBg)
              .padding(horizontal = 6.dp, vertical = 3.dp)
          ) {
            Text(
              text = source.contactProtocol,
              fontSize = 10.sp,
              fontFamily = FontFamily.Monospace,
              color = CryptCyan
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "FP: ${source.pgpKeyFingerprint.take(11)}",
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            color = NoirTextMuted
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          // Debrief & Interview interrogation button
          Button(
            onClick = onDebriefClick,
            colors = ButtonDefaults.buttonColors(
              containerColor = CryptCyan.copy(alpha = 0.15f),
              contentColor = CryptCyan
            ),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.height(30.dp).testTag("debrief_button_${source.id}")
          ) {
            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("INTERVIEW", fontSize = 10.sp, fontWeight = FontWeight.Bold)
          }

          Spacer(modifier = Modifier.width(6.dp))

          // Emergency Burn Source Button
          IconButton(
            onClick = onBurnClick,
            modifier = Modifier.size(28.dp).testTag("burn_source_button")
          ) {
            Icon(
              imageVector = Icons.Default.LocalFireDepartment,
              contentDescription = "Emergency Burn Protocol",
              tint = BurnRed,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      }
    }
  }
}

@Composable
fun InterviewDebriefDialog(
  source: WhistleblowerSource,
  allSources: List<WhistleblowerSource>,
  securityState: VaultSecurityState?,
  storageManager: SecureStorageManager,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val audioService = remember { InterviewAudioService(storageManager) }
  val audioRecorder = remember { EncryptedAudioRecorder(context) }

  var selectedSource by remember { mutableStateOf(source) }
  var interviewTitle by remember { mutableStateOf("Debrief: ${source.codeName} Procurement Disclosures") }
  var interviewTranscript by remember {
    mutableStateOf(
      "Source confirmed CFO signed off on 3 off-the-books transactions to Apex Horizon LLC without audit committee approval. " +
        "Source noted: 'The CFO claimed legal reviewed it in June, but internal legal memos show no record of consultation until September.'"
    )
  }
  var contextNotes by remember { mutableStateOf("Ghost procurement investigation & municipal kickbacks") }
  var encryptToVault by remember { mutableStateOf(true) }

  var isRecording by remember { mutableStateOf(false) }
  var recordingSeconds by remember { mutableIntStateOf(0) }
  var recordedAudio by remember { mutableStateOf<RecordedAudioPayload?>(null) }

  var isAnalyzing by remember { mutableStateOf(false) }
  var analysisResult by remember { mutableStateOf<InterviewAnalysisResult?>(null) }
  var vaultedMemoInfo by remember { mutableStateOf<EncryptedVoiceMemo?>(null) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  val startLiveRecording = {
    try {
      errorMessage = null
      recordedAudio = null
      recordingSeconds = 0
      audioRecorder.startRecording()
      isRecording = true
    } catch (e: Exception) {
      isRecording = false
      errorMessage = "Microphone error: ${e.localizedMessage ?: "Unable to start recording"}"
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      startLiveRecording()
    } else {
      errorMessage = "Microphone permission is required for live voice capture."
    }
  }

  LaunchedEffect(isRecording) {
    while (isRecording) {
      delay(1000L)
      recordingSeconds++
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      audioRecorder.cancelAndShred()
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = CryptCyan)
        Spacer(modifier = Modifier.width(8.dp))
        Text("INTERVIEW DEBRIEF & TRANSCRIPTION", color = CryptCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
        Text(
          text = "SOURCE: ${selectedSource.codeName} (${selectedSource.organization})",
          fontSize = 11.sp,
          fontFamily = FontFamily.Monospace,
          color = InvestigativeGold,
          fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = interviewTitle,
          onValueChange = { interviewTitle = it },
          label = { Text("Interview / Memo Headline") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("interview_title_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Live Microphone Capture Strip (AES-256-GCM In-Memory + Temp File Shredding)
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = NoirSurfaceElevated),
          shape = RoundedCornerShape(8.dp),
          border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isRecording) BurnRed else if (recordedAudio != null) ShieldGreen else CryptCyan.copy(alpha = 0.4f)
          )
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = when {
                    isRecording -> "RECORDING VOICE MEMO (${"%02d:%02d".format(recordingSeconds / 60, recordingSeconds % 60)})"
                    recordedAudio != null -> "AAC AUDIO CAPTURED (${recordedAudio!!.durationSeconds}s • ${recordedAudio!!.bytes.size / 1024} KB)"
                    else -> "LIVE MICROPHONE CAPTURE"
                  },
                  fontSize = 10.sp,
                  fontFamily = FontFamily.Monospace,
                  fontWeight = FontWeight.Bold,
                  color = when {
                    isRecording -> BurnRed
                    recordedAudio != null -> ShieldGreen
                    else -> CryptCyan
                  }
                )
                Text(
                  text = if (isRecording) "Temp file shredded immediately on stop." else "Multimodal Gemini audio transcription & forensics.",
                  fontSize = 10.sp,
                  color = NoirTextMuted
                )
              }

              Button(
                onClick = {
                  if (isRecording) {
                    try {
                      recordedAudio = audioRecorder.stopAndReadBytes()
                      isRecording = false
                    } catch (e: Exception) {
                      isRecording = false
                      errorMessage = e.localizedMessage ?: "Audio capture error"
                    }
                  } else {
                    val hasPerm = ContextCompat.checkSelfPermission(
                      context,
                      Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) {
                      startLiveRecording()
                    } else {
                      permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                  }
                },
                colors = ButtonDefaults.buttonColors(
                  containerColor = if (isRecording) BurnRed else CryptCyan.copy(alpha = 0.2f),
                  contentColor = if (isRecording) Color.White else CryptCyan
                ),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.testTag("record_voice_memo_button")
              ) {
                Icon(
                  imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                  contentDescription = if (isRecording) "Stop Recording" else "Record Audio",
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isRecording) "STOP" else "RECORD", fontSize = 10.sp, fontWeight = FontWeight.Bold)
              }
            }

            if (recordedAudio != null) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.End
              ) {
                TextButton(
                  onClick = { recordedAudio = null }
                ) {
                  Text("Discard Audio Clip", fontSize = 10.sp, color = BurnRed)
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = interviewTranscript,
          onValueChange = { interviewTranscript = it },
          label = { Text("Spoken Notes / Audio Transcript / Verbatim Admissions") },
          modifier = Modifier.fillMaxWidth().height(110.dp).testTag("interview_transcript_input")
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End
        ) {
          TextButton(
            onClick = {
              interviewTranscript = "Source states: 'Payments to Apex Horizon were categorized as emergency software licenses to bypass public bidding. The CFO personally gave me the vendor code.' However, when asked who signed the check, source stated 'It came from the general slush account, nobody had to cosign under $50K.'"
            }
          ) {
            Text("Load Sample Admissions", fontSize = 10.sp, color = CryptCyan)
          }
        }

        OutlinedTextField(
          value = contextNotes,
          onValueChange = { contextNotes = it },
          label = { Text("Investigation Probe Context") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(
            checked = encryptToVault,
            onCheckedChange = { encryptToVault = it },
            colors = CheckboxDefaults.colors(checkedColor = CryptCyan)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "Encrypt to AES-256-GCM Vault (/vault/evidence)",
            fontSize = 11.sp,
            color = NoirTextPrimary
          )
        }

        vaultedMemoInfo?.let { memo ->
          Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            colors = CardDefaults.cardColors(containerColor = NoirSurfaceElevated),
            shape = RoundedCornerShape(8.dp)
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Check, contentDescription = null, tint = ShieldGreen, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("VAULTED & ENCRYPTED AT REST", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ShieldGreen)
              }
              Text(
                text = "FILE: ${memo.encryptedFileName}\nSHA-256: ${memo.sha256Checksum.take(16)}...",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = NoirTextMuted
              )
            }
          }
        }

        errorMessage?.let { err ->
          Text(
            text = err,
            color = BurnRed,
            fontSize = 11.sp,
            modifier = Modifier.padding(vertical = 4.dp)
          )
        }

        analysisResult?.let { res ->
          Spacer(modifier = Modifier.height(10.dp))

          // Extracted Key Admissions
          Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = NoirSurfaceElevated),
            shape = RoundedCornerShape(8.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, ShieldGreen.copy(alpha = 0.5f))
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text("KEY FACTUAL ADMISSIONS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ShieldGreen)
              Spacer(modifier = Modifier.height(4.dp))
              res.extractedAdmissions.forEach { admission ->
                Text("• $admission", fontSize = 11.sp, color = NoirTextPrimary)
              }
            }
          }

          // Contradictions Found
          if (res.contradictionsFound.isNotEmpty()) {
            Card(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              colors = CardDefaults.cardColors(containerColor = NoirSurfaceElevated),
              shape = RoundedCornerShape(8.dp),
              border = androidx.compose.foundation.BorderStroke(1.dp, BurnRed.copy(alpha = 0.5f))
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text("DISCREPANCIES & CONTRADICTIONS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = BurnRed)
                Spacer(modifier = Modifier.height(4.dp))
                res.contradictionsFound.forEach { c ->
                  Text("• $c", fontSize = 11.sp, color = NoirTextPrimary)
                }
              }
            }
          }

          // Cross-Examination Interrogation Questions
          Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = NoirSurfaceElevated),
            shape = RoundedCornerShape(8.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, InvestigativeGold.copy(alpha = 0.5f))
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text("CROSS-EXAMINATION QUESTIONS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = InvestigativeGold)
              Spacer(modifier = Modifier.height(4.dp))
              res.crossExaminationQuestions.forEachIndexed { i, q ->
                Text("${i + 1}. $q", fontSize = 11.sp, color = NoirTextPrimary, modifier = Modifier.padding(vertical = 2.dp))
              }
            }
          }

          // Psychological Assessment
          Card(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            colors = CardDefaults.cardColors(containerColor = NoirSurfaceElevated),
            shape = RoundedCornerShape(8.dp)
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text("TACTICAL POSTURE EVALUATION", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CryptCyan)
              Spacer(modifier = Modifier.height(4.dp))
              Text(res.psychologicalAssessment, fontSize = 11.sp, color = NoirTextSecondary)
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          Button(
            onClick = {
              val debriefReport = """
                CONFIDENTIAL INTERVIEW FORENSIC REPORT
                Source: ${selectedSource.codeName} (${selectedSource.organization})
                Headline: ${res.memoTitle}
                
                ADMISSIONS:
                ${res.extractedAdmissions.joinToString("\n") { "- $it" }}
                
                CONTRADICTIONS IDENTIFIED:
                ${res.contradictionsFound.joinToString("\n") { "- $it" }}
                
                CROSS-EXAMINATION QUESTIONS:
                ${res.crossExaminationQuestions.mapIndexed { idx, q -> "${idx + 1}. $q" }.joinToString("\n")}
                
                TACTICAL DEMEANOR ASSESSMENT:
                ${res.psychologicalAssessment}
              """.trimIndent()

              val shareIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, debriefReport)
                putExtra(Intent.EXTRA_SUBJECT, "Forensic Interview Debrief: ${res.memoTitle}")
                type = "text/plain"
              }
              context.startActivity(Intent.createChooser(shareIntent, "Share Interview Debrief"))
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NoirSurfaceElevated, contentColor = CryptCyan)
          ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("EXPORT DEBRIEF DOSSIER", fontSize = 11.sp)
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val activeAudio = recordedAudio
          if (activeAudio != null || interviewTranscript.isNotBlank()) {
            isAnalyzing = true
            errorMessage = null
            coroutineScope.launch {
              try {
                val masterKey = securityState?.getActiveMasterKey()
                if (encryptToVault && masterKey != null) {
                  val payload = activeAudio?.bytes ?: interviewTranscript.toByteArray(Charsets.UTF_8)
                  val memo = audioService.storeEncryptedMemo(
                    title = interviewTitle,
                    sourceCodename = selectedSource.codeName,
                    rawTextOrAudioData = payload,
                    durationSeconds = activeAudio?.durationSeconds ?: 180,
                    masterKey = masterKey
                  )
                  vaultedMemoInfo = memo
                }

                val result = if (activeAudio != null) {
                  audioService.transcribeAndAnalyzeAudio(
                    memoTitle = interviewTitle,
                    audioBytes = activeAudio.bytes,
                    mimeType = activeAudio.mimeType,
                    investigationContext = contextNotes
                  ).also { res ->
                    if (res.verbatimTranscript.isNotBlank()) {
                      interviewTranscript = res.verbatimTranscript
                    }
                  }
                } else {
                  audioService.analyzeInterview(
                    memoTitle = interviewTitle,
                    interviewTranscript = interviewTranscript,
                    investigationContext = contextNotes
                  )
                }
                analysisResult = result
              } catch (e: Exception) {
                errorMessage = "Forensic analysis failed: ${e.message}"
              } finally {
                isAnalyzing = false
              }
            }
          }
        },
        enabled = !isAnalyzing && !isRecording && (recordedAudio != null || interviewTranscript.isNotBlank()),
        colors = ButtonDefaults.buttonColors(containerColor = CryptCyan, contentColor = Color(0xFF002229)),
        modifier = Modifier.testTag("run_interview_analysis_button")
      ) {
        if (isAnalyzing) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color(0xFF002229), strokeWidth = 2.dp)
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (recordedAudio != null) "TRANSCRIBING..." else "ANALYZING...", fontSize = 11.sp)
        } else {
          Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            if (recordedAudio != null) "TRANSCRIBE & ANALYZE" else "ANALYZE WITH GEMINI",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Close", color = NoirTextSecondary)
      }
    },
    containerColor = NoirSurface,
    shape = RoundedCornerShape(16.dp)
  )
}

@Composable
fun SourceInspectionDialog(
  source: WhistleblowerSource,
  onDismiss: () -> Unit,
  onDebrief: () -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = InvestigativeGold)
        Spacer(modifier = Modifier.width(8.dp))
        Text("SOURCE PROFILE: ${source.codeName}", color = InvestigativeGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
      }
    },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        Text("ORGANIZATION: ${source.organization}", fontSize = 12.sp, color = NoirTextPrimary, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text("CLEARANCE: ${source.clearanceLevel.label}", fontSize = 11.sp, color = CryptCyan)
        Spacer(modifier = Modifier.height(4.dp))
        Text("PROTOCOL: ${source.contactProtocol}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = NoirTextSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        Text("PGP KEY FINGERPRINT:\n${source.pgpKeyFingerprint}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = NoirTextMuted)
        Spacer(modifier = Modifier.height(8.dp))
        Text("VETTING ASSESSMENT:\n${source.notes}", fontSize = 11.sp, color = NoirTextSecondary)
      }
    },
    confirmButton = {
      Button(
        onClick = onDebrief,
        colors = ButtonDefaults.buttonColors(containerColor = CryptCyan, contentColor = Color(0xFF002229))
      ) {
        Text("DEBRIEF & INTERVIEW")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close", color = NoirTextSecondary) }
    },
    containerColor = NoirSurface,
    shape = RoundedCornerShape(16.dp)
  )
}

@Composable
fun AddSourceDialog(
  onDismiss: () -> Unit,
  onSave: (String, String, SensitivityLevel, String, String, String) -> Unit
) {
  var codename by remember { mutableStateOf("") }
  var organization by remember { mutableStateOf("") }
  var clearance by remember { mutableStateOf(SensitivityLevel.TOP_SECRET) }
  var protocol by remember { mutableStateOf("Tor Onion v3 Hidden Service") }
  var fingerprint by remember { mutableStateOf("9E3A 8B2C 4F11 00DE") }
  var notes by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Person, contentDescription = null, tint = InvestigativeGold)
        Spacer(modifier = Modifier.width(8.dp))
        Text("ENROLL NEW PROTECTED SOURCE", color = InvestigativeGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
        OutlinedTextField(
          value = codename,
          onValueChange = { codename = it },
          label = { Text("Cryptographic Codename (e.g. Deep Osprey)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_source_codename_input")
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = organization,
          onValueChange = { organization = it },
          label = { Text("Agency / Department Attribution") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = protocol,
          onValueChange = { protocol = it },
          label = { Text("Secure Channel (e.g. Tor Onion / Briar / Dead Drop)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = fingerprint,
          onValueChange = { fingerprint = it },
          label = { Text("PGP / Public Key Fingerprint") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Vetting Notes & Risk Assessment") },
          modifier = Modifier.fillMaxWidth().height(90.dp)
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (codename.isNotBlank()) {
            onSave(codename, organization, clearance, protocol, fingerprint, notes)
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = InvestigativeGold, contentColor = Color(0xFF261900))
      ) {
        Text("SAVE TO VAULT")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = NoirTextSecondary)
      }
    },
    containerColor = NoirSurface,
    shape = RoundedCornerShape(16.dp)
  )
}
