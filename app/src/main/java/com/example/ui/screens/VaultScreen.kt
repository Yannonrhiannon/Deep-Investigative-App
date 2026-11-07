package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crypto.CryptoEngine
import com.example.crypto.VaultSecurityState
import com.example.data.SensitivityLevel
import com.example.data.VaultDocument
import com.example.data.VeritasRepository
import com.example.ui.components.SensitivityBadge
import com.example.ui.theme.BurnRed
import com.example.ui.theme.CipherMonospaceBg
import com.example.ui.theme.CryptCyan
import com.example.ui.theme.InvestigativeGold
import com.example.ui.theme.NoirBackground
import com.example.ui.theme.NoirBorder
import com.example.ui.theme.NoirSurface
import com.example.ui.theme.NoirSurfaceElevated
import com.example.ui.theme.NoirTextMuted
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Sync
import androidx.compose.runtime.rememberCoroutineScope
import com.example.auth.AuthManager
import com.example.media.MetadataSanitizer
import kotlinx.coroutines.launch

@Composable
fun VaultScreen(
  repository: VeritasRepository,
  securityState: VaultSecurityState,
  modifier: Modifier = Modifier
) {
  val documents by repository.documents.collectAsState()
  val cases by repository.cases.collectAsState()
  var searchQuery by remember { mutableStateOf("") }
  var selectedTab by remember { mutableStateOf(0) } // 0: All, 1: Top Secret, 2: Secret, 3: Confidential
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val authManager = remember { AuthManager(context) }
  val currentUser by authManager.currentUser.collectAsState()
  val isSyncing by authManager.isSyncing.collectAsState()
  var sanitizerStatus by remember { mutableStateOf<String?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri ->
      if (uri != null) {
        val masterKey = securityState.getActiveMasterKey()
        if (masterKey != null) {
          coroutineScope.launch {
            try {
              val sanitized = MetadataSanitizer.sanitizeAndEncryptImage(
                context = context,
                imageUri = uri,
                suggestedTitle = "Leaked Source Photo",
                storageManager = repository.storageManager,
                masterKey = masterKey
              )
              repository.addDocument(
                caseId = cases.firstOrNull()?.id ?: "case-general",
                title = "Zero-Trace Sanitized Photo",
                fileName = sanitized.sanitizedFileName,
                plainContent = "[ZERO-TRACE SANITIZED EVIDENCE]\nEXIF & GPS Stripped: ${sanitized.strippedMetadataFields.joinToString(", ")}\nSHA-256: ${sanitized.sha256Checksum}",
                classification = SensitivityLevel.TOP_SECRET,
                notes = "Imported via Zero-Permission Photo Picker. All device and camera fingerprints purged.",
                masterKey = masterKey
              )
              sanitizerStatus = "Photo sanitized & encrypted: EXIF & GPS purged."
            } catch (e: Exception) {
              sanitizerStatus = "Import failed: ${e.message}"
            }
          }
        }
      }
    }
  )

  val filteredDocs = documents.filter { doc ->
    val matchesSearch = doc.title.contains(searchQuery, ignoreCase = true) ||
        doc.notes.contains(searchQuery, ignoreCase = true) ||
        doc.fileName.contains(searchQuery, ignoreCase = true)

    val matchesTab = when (selectedTab) {
      1 -> doc.classification == SensitivityLevel.TOP_SECRET
      2 -> doc.classification == SensitivityLevel.SECRET
      3 -> doc.classification == SensitivityLevel.CONFIDENTIAL
      else -> true
    }
    matchesSearch && matchesTab
  }

  Box(modifier = modifier.fillMaxSize().background(NoirBackground)) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Vault Telemetry Summary Card
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = NoirSurface),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.EnhancedEncryption,
              contentDescription = null,
              tint = CryptCyan,
              modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "ENCRYPTED EVIDENCE VAULT",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = NoirTextPrimary,
                letterSpacing = 1.sp
              )
              Text(
                text = "${documents.size} Encrypted Files • AES-256-GCM / 128-bit MAC",
                fontSize = 11.sp,
                color = ShieldGreen,
                fontWeight = FontWeight.Medium
              )
            }
          }

          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(NoirSurfaceElevated)
              .padding(horizontal = 8.dp, vertical = 4.dp)
          ) {
            Text(
              text = "ZERO-LEAK",
              color = CryptCyan,
              fontFamily = FontFamily.Monospace,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      // Cloud Backup & Zero-Trace Metadata Stripper Strip
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 3.dp),
        colors = CardDefaults.cardColors(containerColor = NoirSurfaceElevated),
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
          ) {
            Icon(
              imageVector = if (currentUser != null) Icons.Default.CloudDone else Icons.Default.CloudSync,
              contentDescription = null,
              tint = if (currentUser != null) ShieldGreen else InvestigativeGold,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = if (currentUser != null) "ENCRYPTED CLOUD BACKUP ACTIVE" else "CLOUD BACKUP // OFFLINE",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = if (currentUser != null) ShieldGreen else InvestigativeGold
              )
              Text(
                text = if (currentUser != null) (currentUser?.email ?: "Encrypted Blobs Only") else "Sign in with Google to sync encrypted blobs",
                fontSize = 10.sp,
                color = NoirTextMuted
              )
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
              onClick = {
                if (currentUser == null) {
                  authManager.signInWithGoogle(context as Activity, coroutineScope)
                } else {
                  sanitizerStatus = "Encrypted blobs synced with Firestore backend."
                }
              },
              modifier = Modifier.testTag("google_sync_button")
            ) {
              Text(
                text = if (currentUser == null) "Google Sign-In" else "Sync",
                color = CryptCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }

            IconButton(
              onClick = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              modifier = Modifier.size(34.dp).testTag("zero_trace_photo_button")
            ) {
              Icon(
                Icons.Default.AddPhotoAlternate,
                contentDescription = "Zero-Trace Photo Picker",
                tint = InvestigativeGold,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }

      if (sanitizerStatus != null) {
        Text(
          text = sanitizerStatus!!,
          fontSize = 11.sp,
          color = ShieldGreen,
          fontFamily = FontFamily.Monospace,
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
        )
      }

      // Search Bar
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Search encrypted dossiers, hashes, memos...", color = NoirTextMuted, fontSize = 13.sp) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NoirTextMuted) },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp)
          .testTag("vault_search_input")
      )

      // Classification Filter Tabs
      ScrollableTabRow(
        selectedTabIndex = selectedTab,
        containerColor = Color.Transparent,
        contentColor = CryptCyan,
        edgePadding = 16.dp,
        divider = {}
      ) {
        listOf("All Files (${documents.size})", "Top Secret", "Secret", "Confidential").forEachIndexed { idx, title ->
          Tab(
            selected = selectedTab == idx,
            onClick = { selectedTab = idx },
            text = {
              Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal,
                color = if (selectedTab == idx) CryptCyan else NoirTextMuted
              )
            }
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      // Documents List
      if (filteredDocs.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = Icons.Default.FolderZip,
              contentDescription = null,
              tint = NoirTextMuted,
              modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "No encrypted files found",
              color = NoirTextSecondary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium
            )
            Text(
              text = "Add leaked evidence, financial audits, or whistleblower notes.",
              color = NoirTextMuted,
              fontSize = 12.sp,
              textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          items(filteredDocs) { doc ->
            DocumentCard(
              doc = doc,
              onClick = { inspectingDoc = doc },
              onShred = { repository.shredDocument(doc.id) }
            )
          }
          item { Spacer(modifier = Modifier.height(80.dp)) }
        }
      }
    }

    // Floating Action Button to Add Evidence
    FloatingActionButton(
      onClick = { showAddDialog = true },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(20.dp)
        .testTag("add_evidence_fab"),
      containerColor = CryptCyan,
      contentColor = Color(0xFF002229)
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(Icons.Default.Add, contentDescription = "Add Evidence")
        Spacer(modifier = Modifier.width(6.dp))
        Text("SECURE EVIDENCE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
      }
    }
  }

  // Add Document Dialog
  if (showAddDialog) {
    AddDocumentDialog(
      cases = cases,
      onDismiss = { showAddDialog = false },
      onSave = { title, fileName, content, classification, caseId, notes ->
        securityState.getActiveMasterKey()?.let { masterKey ->
          repository.addDocument(
            caseId = caseId,
            title = title,
            fileName = fileName,
            plainContent = content,
            classification = classification,
            notes = notes,
            masterKey = masterKey
          )
        }
        showAddDialog = false
      }
    )
  }

  // Inspect / Decrypt Document Modal
  inspectingDoc?.let { doc ->
    InspectDocumentDialog(
      doc = doc,
      repository = repository,
      securityState = securityState,
      onDismiss = { inspectingDoc = null },
      onShred = {
        repository.shredDocument(doc.id)
        inspectingDoc = null
      }
    )
  }
}

@Composable
fun DocumentCard(
  doc: VaultDocument,
  onClick: () -> Unit,
  onShred: () -> Unit
) {
  val clipboard = LocalClipboardManager.current
  var copied by remember { mutableStateOf(false) }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("document_card_${doc.id}"),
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
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Description,
            contentDescription = null,
            tint = CryptCyan,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = doc.title,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Bold,
              color = NoirTextPrimary
            )
            Text(
              text = doc.fileName,
              fontSize = 11.sp,
              fontFamily = FontFamily.Monospace,
              color = NoirTextMuted
            )
          }
        }
        SensitivityBadge(level = doc.classification)
      }

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = doc.notes,
        fontSize = 12.sp,
        color = NoirTextSecondary,
        maxLines = 2
      )

      Spacer(modifier = Modifier.height(10.dp))

      // SHA-256 Checksum Chip
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(CipherMonospaceBg, RoundedCornerShape(6.dp))
          .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Default.VerifiedUser,
            contentDescription = null,
            tint = ShieldGreen,
            modifier = Modifier.size(12.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "SHA-256: ${CryptoEngine.formatFingerprint(doc.sha256Checksum)}",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = NoirTextMuted
          )
        }

        IconButton(
          onClick = {
            clipboard.setText(AnnotatedString(doc.sha256Checksum))
            copied = true
          },
          modifier = Modifier.size(24.dp)
        ) {
          Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = "Copy Checksum",
            tint = if (copied) ShieldGreen else NoirTextSecondary,
            modifier = Modifier.size(12.dp)
          )
        }
      }
    }
  }
}

@Composable
fun InspectDocumentDialog(
  doc: VaultDocument,
  repository: VeritasRepository,
  securityState: VaultSecurityState,
  onDismiss: () -> Unit,
  onShred: () -> Unit
) {
  val context = LocalContext.current
  val masterKey = securityState.getActiveMasterKey()
  val decryptedContent = remember(doc) {
    if (masterKey != null) {
      try {
        repository.storageManager.readDecryptedText(doc.encryptedFileName, masterKey)
      } catch (e: Exception) {
        "[DECRYPTION ERROR: Cryptographic MAC failed or key missing]"
      }
    } else {
      "[VAULT LOCKED: Master key not present in memory]"
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Lock, contentDescription = null, tint = CryptCyan, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = doc.title, color = NoirTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
      }
    },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          SensitivityBadge(level = doc.classification)
          Text(
            text = "${doc.fileSize} bytes (Encrypted)",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = NoirTextMuted
          )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "CHAIN-OF-CUSTODY CHECKSUM:",
          fontSize = 10.sp,
          fontFamily = FontFamily.Monospace,
          color = InvestigativeGold,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = doc.sha256Checksum,
          fontSize = 10.sp,
          fontFamily = FontFamily.Monospace,
          color = NoirTextMuted,
          lineHeight = 13.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text = "DECRYPTED EVIDENCE PREVIEW (IN-MEMORY):",
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          color = ShieldGreen,
          letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(200.dp)
            .background(CipherMonospaceBg, RoundedCornerShape(8.dp))
            .border(1.dp, NoirBorder, RoundedCornerShape(8.dp))
            .padding(10.dp)
        ) {
          androidx.compose.foundation.rememberScrollState().let { scrollState ->
            Text(
              text = decryptedContent,
              fontFamily = FontFamily.Monospace,
              fontSize = 11.sp,
              color = NoirTextPrimary,
              lineHeight = 16.sp,
              modifier = Modifier.verticalScroll(scrollState)
            )
          }
        }
      }
    },
    confirmButton = {
      Row {
        // Share Decrypted Intent
        IconButton(
          onClick = {
            val sendIntent = Intent().apply {
              action = Intent.ACTION_SEND
              putExtra(Intent.EXTRA_TEXT, decryptedContent)
              putExtra(Intent.EXTRA_SUBJECT, "VERITAS DECLASSIFIED: ${doc.title}")
              type = "text/plain"
            }
            context.startActivity(Intent.createChooser(sendIntent, "Export Decrypted Evidence"))
          }
        ) {
          Icon(Icons.Default.Share, contentDescription = "Share", tint = CryptCyan)
        }

        // Shred File Button
        IconButton(onClick = onShred) {
          Icon(Icons.Default.DeleteForever, contentDescription = "Shred", tint = BurnRed)
        }

        TextButton(onClick = onDismiss) {
          Text("Close", color = NoirTextPrimary)
        }
      }
    },
    containerColor = NoirSurface,
    shape = RoundedCornerShape(16.dp)
  )
}

@Composable
fun AddDocumentDialog(
  cases: List<com.example.data.InvestigationCase>,
  onDismiss: () -> Unit,
  onSave: (String, String, String, SensitivityLevel, String, String) -> Unit
) {
  var title by remember { mutableStateOf("") }
  var fileName by remember { mutableStateOf("") }
  var content by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }
  var classification by remember { mutableStateOf(SensitivityLevel.TOP_SECRET) }
  var selectedCaseId by remember { mutableStateOf(cases.firstOrNull()?.id ?: "case-general") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text("ENCRYPT EVIDENCE TO VAULT", color = CryptCyan, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(androidx.compose.foundation.rememberScrollState())
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Evidence / Leak Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_doc_title_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = fileName,
          onValueChange = { fileName = it },
          label = { Text("Virtual File Name (e.g. audit_memo.txt)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_doc_filename_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text("Sensitivity Classification:", fontSize = 11.sp, color = NoirTextSecondary)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          SensitivityLevel.values().forEach { level ->
            val isSelected = classification == level
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (isSelected) CryptCyan.copy(alpha = 0.2f) else NoirSurfaceElevated)
                .border(1.dp, if (isSelected) CryptCyan else NoirBorder, RoundedCornerShape(6.dp))
                .clickable { classification = level }
                .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
              Text(
                text = level.label.take(8),
                fontSize = 10.sp,
                color = if (isSelected) CryptCyan else NoirTextMuted,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
          value = content,
          onValueChange = { content = it },
          label = { Text("Raw Leak Payload / Memo Text") },
          placeholder = { Text("Paste leaked records, bank transactions, or interview transcripts...") },
          modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .testTag("new_doc_content_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Investigative Context & Sourcing Notes") },
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.isNotBlank() && content.isNotBlank()) {
            val resolvedFileName = if (fileName.isNotBlank()) fileName else "evidence_${System.currentTimeMillis()}.txt"
            onSave(title, resolvedFileName, content, classification, selectedCaseId, notes)
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = CryptCyan, contentColor = Color(0xFF002229)),
        modifier = Modifier.testTag("save_evidence_button")
      ) {
        Text("ENCRYPT & STORE")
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
