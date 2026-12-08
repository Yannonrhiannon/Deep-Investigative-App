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
import com.example.ui.theme.NoirTextPrimary
import com.example.ui.theme.NoirTextSecondary
import com.example.ui.theme.ShieldGreen
import android.app.Activity
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.example.auth.AuthManager
import com.example.data.cloud.VaultCloudBackupRepository
import com.example.data.notes.ResearchNotesSyncRepository
import com.example.data.sql.SqlVaultMetrics
import com.example.media.MetadataSanitizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
  var showAddDialog by remember { mutableStateOf(false) }
  var showSqlInspector by remember { mutableStateOf(false) }
  var inspectingDoc by remember { mutableStateOf<VaultDocument?>(null) }
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val authManager = remember { AuthManager(context) }
  val cloudBackupRepo = remember { VaultCloudBackupRepository(context) }
  val notesSyncRepo = remember { ResearchNotesSyncRepository.create(context) }
  val currentUser by authManager.currentUser.collectAsState()
  val isAuthLoading by authManager.isSyncing.collectAsState()
  val authError by authManager.authError.collectAsState()
  var isCloudSyncing by remember { mutableStateOf(false) }
  var sanitizerStatus by remember { mutableStateOf<String?>(null) }
  var isStatusError by remember { mutableStateOf(false) }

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
              repository.addPreEncryptedDocument(
                caseId = cases.firstOrNull()?.id ?: "case-general",
                title = "Zero-Trace Sanitized Photo",
                fileName = sanitized.sanitizedFileName,
                encryptedFileName = sanitized.encryptedFileName,
                mimeType = "image/jpeg",
                fileSize = sanitized.fileSizeBytes,
                sha256Checksum = sanitized.sha256Checksum,
                classification = SensitivityLevel.TOP_SECRET,
                notes = "EXIF & GPS Stripped: ${sanitized.strippedMetadataFields.joinToString(", ")}. Imported via Zero-Permission Photo Picker.",
                masterKey = masterKey
              )
              sanitizerStatus = "Photo sanitized & encrypted: EXIF & GPS purged."
              isStatusError = false
            } catch (e: Exception) {
              sanitizerStatus = "Import failed: ${e.message}"
              isStatusError = true
            }
          }
        }
      }
    }
  )

  val documentPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
    onResult = { uri: Uri? ->
      if (uri != null) {
        val masterKey = securityState.getActiveMasterKey()
        if (masterKey != null) {
          coroutineScope.launch {
            try {
              val (displayName, mimeType) = withContext(Dispatchers.IO) {
                var queriedName = "imported_evidence.bin"
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                  val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                  if (idx >= 0 && cursor.moveToFirst()) {
                    queriedName = cursor.getString(idx) ?: queriedName
                  }
                }
                val resolvedMime = context.contentResolver.getType(uri) ?: when {
                  queriedName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
                  queriedName.endsWith(".json", ignoreCase = true) -> "application/json"
                  queriedName.endsWith(".csv", ignoreCase = true) -> "text/csv"
                  queriedName.endsWith(".txt", ignoreCase = true) -> "text/plain"
                  queriedName.endsWith(".jpg", ignoreCase = true) || queriedName.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
                  queriedName.endsWith(".png", ignoreCase = true) -> "image/png"
                  else -> "application/octet-stream"
                }
                queriedName to resolvedMime
              }

              if (mimeType.startsWith("image/")) {
                val sanitized = MetadataSanitizer.sanitizeAndEncryptImage(
                  context = context,
                  imageUri = uri,
                  suggestedTitle = displayName,
                  storageManager = repository.storageManager,
                  masterKey = masterKey
                )
                repository.addPreEncryptedDocument(
                  caseId = cases.firstOrNull()?.id ?: "case-general",
                  title = displayName.substringBeforeLast('.').ifBlank { "Imported Image" },
                  fileName = sanitized.sanitizedFileName,
                  encryptedFileName = sanitized.encryptedFileName,
                  mimeType = "image/jpeg",
                  fileSize = sanitized.fileSizeBytes,
                  sha256Checksum = sanitized.sha256Checksum,
                  classification = SensitivityLevel.SECRET,
                  notes = "EXIF & GPS Stripped: ${sanitized.strippedMetadataFields.joinToString(", ")}.",
                  masterKey = masterKey
                )
                sanitizerStatus = "Imported & sanitized image '$displayName'."
                isStatusError = false
              } else {
                val maxImportBytes = 25 * 1024 * 1024
                val (encFile, encSize, checksum) = withContext(Dispatchers.IO) {
                  val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalArgumentException("Unable to read selected document.")
                  try {
                    require(rawBytes.size <= maxImportBytes) {
                      "File exceeds 25 MB in-memory AES-GCM limit."
                    }
                    repository.storageManager.storeEncryptedData(rawBytes, masterKey)
                  } finally {
                    rawBytes.fill(0)
                  }
                }
                repository.addPreEncryptedDocument(
                  caseId = cases.firstOrNull()?.id ?: "case-general",
                  title = displayName.substringBeforeLast('.').ifBlank { displayName },
                  fileName = displayName,
                  encryptedFileName = encFile,
                  mimeType = mimeType,
                  fileSize = encSize,
                  sha256Checksum = checksum,
                  classification = SensitivityLevel.TOP_SECRET,
                  notes = "Imported via zero-permission Android document picker ($mimeType). Encrypted at rest with AES-256-GCM.",
                  masterKey = masterKey
                )
                sanitizerStatus = "Encrypted '$displayName' into vault ($encSize bytes)."
                isStatusError = false
              }
            } catch (e: Exception) {
              sanitizerStatus = "File import failed: ${e.message}"
              isStatusError = true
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

          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(NoirSurfaceElevated)
              .border(1.dp, CryptCyan.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
              .clickable { showSqlInspector = true }
              .padding(horizontal = 8.dp, vertical = 5.dp)
              .testTag("sql_vault_inspector_button"),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.Storage, contentDescription = "SQL Vault Schema", tint = CryptCyan, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "SQL VAULT",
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
            if (isAuthLoading || isCloudSyncing) {
              CircularProgressIndicator(
                modifier = Modifier.size(16.dp).padding(end = 4.dp),
                color = CryptCyan,
                strokeWidth = 2.dp
              )
            }
            if (currentUser == null) {
              TextButton(
                onClick = {
                  authManager.signInWithGoogle(context as Activity, coroutineScope) {
                    sanitizerStatus = "Google account connected. Tap Sync to back up encrypted blobs."
                    isStatusError = false
                  }
                },
                enabled = !isAuthLoading,
                modifier = Modifier.testTag("google_sync_button")
              ) {
                Text(
                  text = "Google Sign-In",
                  color = CryptCyan,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            } else {
              TextButton(
                onClick = {
                  val masterKey = securityState.getActiveMasterKey()
                  val uid = currentUser?.uid
                  if (masterKey != null && !uid.isNullOrBlank()) {
                    coroutineScope.launch {
                      isCloudSyncing = true
                      val vaultRes = cloudBackupRepo.syncVaultToCloud(repository, masterKey)
                      val notesRes = notesSyncRepo.syncPendingAndPullFromCloud("probe-offshore", uid)
                      isCloudSyncing = false
                      if (vaultRes.isSuccess && notesRes.isSuccess) {
                        val uploaded = vaultRes.getOrNull()?.uploadedRecords ?: 0
                        val nSummary = notesRes.getOrNull()
                        sanitizerStatus = "Synced $uploaded encrypted vault blobs & ${nSummary?.uploadedCount ?: 0} notes to Firestore."
                        isStatusError = false
                      } else {
                        val err = vaultRes.exceptionOrNull()?.localizedMessage
                          ?: notesRes.exceptionOrNull()?.localizedMessage
                          ?: "Cloud sync failed"
                        sanitizerStatus = "Sync error: $err"
                        isStatusError = true
                      }
                    }
                  }
                },
                enabled = !isCloudSyncing,
                modifier = Modifier.testTag("google_sync_button")
              ) {
                Text(
                  text = "Sync",
                  color = CryptCyan,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold
                )
              }

              IconButton(
                onClick = {
                  val masterKey = securityState.getActiveMasterKey()
                  val uid = currentUser?.uid
                  if (masterKey != null && !uid.isNullOrBlank()) {
                    coroutineScope.launch {
                      isCloudSyncing = true
                      val vaultRes = cloudBackupRepo.restoreVaultFromCloud(repository, masterKey)
                      val notesRes = notesSyncRepo.syncPendingAndPullFromCloud("probe-offshore", uid)
                      isCloudSyncing = false
                      if (vaultRes.isSuccess) {
                        val res = vaultRes.getOrNull()
                        val pulledNotes = notesRes.getOrNull()?.pulledCount ?: 0
                        sanitizerStatus = "Restored ${res?.restoredRecords ?: 0} vault records & $pulledNotes notes (${res?.skippedRecords ?: 0} skipped)."
                        isStatusError = false
                      } else {
                        sanitizerStatus = "Restore failed: ${vaultRes.exceptionOrNull()?.localizedMessage ?: "Unknown error"}"
                        isStatusError = true
                      }
                    }
                  }
                },
                enabled = !isCloudSyncing,
                modifier = Modifier.size(34.dp).testTag("cloud_restore_button")
              ) {
                Icon(
                  Icons.Default.CloudDownload,
                  contentDescription = "Restore Encrypted Vault from Cloud",
                  tint = ShieldGreen,
                  modifier = Modifier.size(18.dp)
                )
              }

              IconButton(
                onClick = {
                  authManager.signOut(coroutineScope) {
                    sanitizerStatus = "Signed out of cloud backup."
                    isStatusError = false
                  }
                },
                modifier = Modifier.size(32.dp).testTag("google_signout_button")
              ) {
                Icon(
                  Icons.AutoMirrored.Filled.Logout,
                  contentDescription = "Sign out",
                  tint = NoirTextMuted,
                  modifier = Modifier.size(16.dp)
                )
              }
            }

            IconButton(
              onClick = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              modifier = Modifier.testTag("zero_trace_photo_button")
            ) {
              Icon(
                Icons.Default.AddPhotoAlternate,
                contentDescription = "Zero-Trace Photo Picker",
                tint = InvestigativeGold,
                modifier = Modifier.size(18.dp)
              )
            }

            IconButton(
              onClick = {
                documentPickerLauncher.launch(arrayOf("text/*", "application/pdf", "application/json", "image/*"))
              },
              modifier = Modifier.testTag("import_document_file_button")
            ) {
              Icon(
                Icons.Default.AttachFile,
                contentDescription = "Import Document File",
                tint = CryptCyan,
                modifier = Modifier.size(18.dp)
              )
            }
          }
        }
      }

      val statusMsg = sanitizerStatus ?: authError
      if (statusMsg != null) {
        Text(
          text = statusMsg,
          fontSize = 11.sp,
          color = if (isStatusError || (sanitizerStatus == null && authError != null)) BurnRed else ShieldGreen,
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

  // Encrypted SQLite Schema & Metrics Inspector
  if (showSqlInspector) {
    SqlVaultInspectorDialog(
      repository = repository,
      onDismiss = { showSqlInspector = false }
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

private sealed interface DecryptedPreviewState {
  data class TextPreview(val text: String) : DecryptedPreviewState
  data class ImagePreview(val bitmap: ImageBitmap) : DecryptedPreviewState
  data class BinaryVerifiedPreview(
    val mimeType: String,
    val decryptedBytesCount: Int,
    val checksumVerified: Boolean
  ) : DecryptedPreviewState
  data class ErrorPreview(val message: String) : DecryptedPreviewState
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
  val isImage = doc.mimeType.startsWith("image/")
  val isTextReadable = doc.mimeType.startsWith("text/") || doc.mimeType == "application/json"

  val previewState: DecryptedPreviewState = remember(doc, masterKey) {
    if (masterKey == null) {
      DecryptedPreviewState.ErrorPreview("[VAULT LOCKED: Master key not present in memory]")
    } else {
      try {
        when {
          isImage -> {
            val rawBytes = repository.storageManager.readDecryptedData(doc.encryptedFileName, masterKey)
            try {
              val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                ?: return@remember DecryptedPreviewState.ErrorPreview(
                  "[DECODE ERROR: Decrypted bytes could not be decoded as an image. Legacy metadata note stored instead.]"
                )
              DecryptedPreviewState.ImagePreview(decoded.asImageBitmap())
            } finally {
              rawBytes.fill(0)
            }
          }
          isTextReadable -> {
            val text = repository.storageManager.readDecryptedText(doc.encryptedFileName, masterKey)
            DecryptedPreviewState.TextPreview(text)
          }
          else -> {
            val rawBytes = repository.storageManager.readDecryptedData(doc.encryptedFileName, masterKey)
            try {
              val actualSha = CryptoEngine.computeSha256(rawBytes)
              DecryptedPreviewState.BinaryVerifiedPreview(
                mimeType = doc.mimeType,
                decryptedBytesCount = rawBytes.size,
                checksumVerified = actualSha == doc.sha256Checksum
              )
            } finally {
              rawBytes.fill(0)
            }
          }
        }
      } catch (e: Exception) {
        DecryptedPreviewState.ErrorPreview("[DECRYPTION ERROR: Cryptographic MAC failed or key missing]")
      }
    }
  }

  val shareableText = remember(previewState, doc) {
    when (previewState) {
      is DecryptedPreviewState.TextPreview -> previewState.text
      is DecryptedPreviewState.ImagePreview ->
        "VERITAS VERIFIED IMAGE RECORD\nTitle: ${doc.title}\nSanitized File: ${doc.fileName}\nSHA-256: ${doc.sha256Checksum}\nNotes: ${doc.notes}"
      is DecryptedPreviewState.BinaryVerifiedPreview ->
        "VERITAS CHAIN-OF-CUSTODY RECORD\nTitle: ${doc.title}\nFile: ${doc.fileName} (${previewState.mimeType})\nPlaintext Size: ${previewState.decryptedBytesCount} bytes\nChecksum Match: ${previewState.checksumVerified}\nSHA-256: ${doc.sha256Checksum}"
      is DecryptedPreviewState.ErrorPreview -> previewState.message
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
          text = when (previewState) {
            is DecryptedPreviewState.ImagePreview -> "DECRYPTED PHOTO PREVIEW (IN-MEMORY, EXIF STRIPPED):"
            is DecryptedPreviewState.BinaryVerifiedPreview -> "BINARY EVIDENCE INTEGRITY VERIFICATION:"
            else -> "DECRYPTED EVIDENCE PREVIEW (IN-MEMORY):"
          },
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          color = ShieldGreen,
          letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp, max = 230.dp)
            .background(CipherMonospaceBg, RoundedCornerShape(8.dp))
            .border(1.dp, NoirBorder, RoundedCornerShape(8.dp))
            .padding(10.dp)
        ) {
          when (previewState) {
            is DecryptedPreviewState.ImagePreview -> {
              Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Image(
                  bitmap = previewState.bitmap,
                  contentDescription = "Decrypted photo preview: ${doc.title}",
                  contentScale = ContentScale.Fit,
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 175.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .testTag("decrypted_image_preview")
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = doc.notes,
                  fontFamily = FontFamily.Monospace,
                  fontSize = 10.sp,
                  color = ShieldGreen,
                  lineHeight = 14.sp
                )
              }
            }
            is DecryptedPreviewState.BinaryVerifiedPreview -> {
              Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Text(
                  text = if (previewState.checksumVerified) {
                    "STATUS: AES-256-GCM MAC & SHA-256 VERIFIED"
                  } else {
                    "STATUS: CHECKSUM MISMATCH DETECTED"
                  },
                  fontFamily = FontFamily.Monospace,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (previewState.checksumVerified) ShieldGreen else BurnRed
                )
                Text(
                  text = "MIME Type: ${previewState.mimeType}\nFile Name: ${doc.fileName}\nDecrypted Payload: ${previewState.decryptedBytesCount} bytes\nEncrypted Blob: ${doc.encryptedFileName}",
                  fontFamily = FontFamily.Monospace,
                  fontSize = 11.sp,
                  color = NoirTextPrimary,
                  lineHeight = 16.sp
                )
                Text(
                  text = doc.notes,
                  fontSize = 11.sp,
                  color = NoirTextSecondary,
                  lineHeight = 15.sp
                )
              }
            }
            is DecryptedPreviewState.TextPreview -> {
              Text(
                text = previewState.text,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = NoirTextPrimary,
                lineHeight = 16.sp,
                modifier = Modifier.verticalScroll(rememberScrollState())
              )
            }
            is DecryptedPreviewState.ErrorPreview -> {
              Text(
                text = previewState.message,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = BurnRed,
                lineHeight = 16.sp
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Row {
        IconButton(
          onClick = {
            val sendIntent = Intent().apply {
              action = Intent.ACTION_SEND
              putExtra(Intent.EXTRA_TEXT, shareableText)
              putExtra(Intent.EXTRA_SUBJECT, "VERITAS DECLASSIFIED: ${doc.title}")
              type = "text/plain"
            }
            context.startActivity(Intent.createChooser(sendIntent, "Export Evidence Record"))
          }
        ) {
          Icon(Icons.Default.Share, contentDescription = "Share", tint = CryptCyan)
        }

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

@Composable
fun SqlVaultInspectorDialog(
  repository: VeritasRepository,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  var metrics by remember { mutableStateOf<SqlVaultMetrics?>(null) }
  var schemaDdl by remember { mutableStateOf("") }
  var copied by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    metrics = repository.getSqlMetrics()
    schemaDdl = repository.loadSqlSchemaDdl()
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Storage, contentDescription = null, tint = CryptCyan)
        Spacer(modifier = Modifier.width(8.dp))
        Text("ENCRYPTED SQLITE VAULT", color = CryptCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = NoirSurfaceElevated),
          shape = RoundedCornerShape(8.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, ShieldGreen.copy(alpha = 0.4f))
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text(
              text = "ENGINE: ROOM SQLITE • AES-256-GCM AT REST",
              fontSize = 10.sp,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Bold,
              color = ShieldGreen
            )
            Spacer(modifier = Modifier.height(6.dp))
            val m = metrics
            if (m != null) {
              Text(
                text = """
                  investigation_cases    : ${m.casesCount} rows
                  vault_documents        : ${m.documentsCount} rows
                  whistleblower_sources  : ${m.sourcesCount} rows
                  encrypted_dispatches   : ${m.dispatchesCount} rows
                  foia_requests          : ${m.foiaCount} rows
                  timeline_events        : ${m.timelineCount} rows
                  pre_publication_audits : ${m.auditsCount} rows
                  network_entities       : ${m.entitiesCount} rows
                  entity_relations       : ${m.relationsCount} rows
                  TOTAL ENCRYPTED ROWS   : ${m.totalRows}
                """.trimIndent(),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = NoirTextPrimary,
                lineHeight = 15.sp
              )
            } else {
              Text("Querying encrypted tables...", fontSize = 11.sp, color = NoirTextMuted)
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
          text = "SQL DDL SCHEMA (veritas_vault_schema.sql)",
          fontSize = 10.sp,
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Bold,
          color = InvestigativeGold
        )
        Spacer(modifier = Modifier.height(4.dp))

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(CipherMonospaceBg)
            .border(1.dp, NoirBorder, RoundedCornerShape(8.dp))
            .padding(10.dp)
            .verticalScroll(rememberScrollState())
        ) {
          Text(
            text = schemaDdl.ifBlank { "Loading DDL..." },
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            color = NoirTextSecondary,
            lineHeight = 13.sp
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          clipboard.setText(AnnotatedString(schemaDdl))
          copied = true
        },
        colors = ButtonDefaults.buttonColors(containerColor = CryptCyan, contentColor = Color(0xFF002229)),
        modifier = Modifier.testTag("copy_sql_schema_button")
      ) {
        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (copied) "SQL COPIED" else "COPY SQL DDL", fontSize = 11.sp, fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      Row {
        TextButton(
          onClick = {
            val share = Intent().apply {
              action = Intent.ACTION_SEND
              putExtra(Intent.EXTRA_TEXT, schemaDdl)
              putExtra(Intent.EXTRA_SUBJECT, "veritas_vault_schema.sql")
              type = "text/plain"
            }
            context.startActivity(Intent.createChooser(share, "Export SQL Schema"))
          }
        ) {
          Text("Export", color = InvestigativeGold, fontSize = 12.sp)
        }
        TextButton(onClick = onDismiss) {
          Text("Close", color = NoirTextSecondary, fontSize = 12.sp)
        }
      }
    },
    containerColor = NoirSurface,
    shape = RoundedCornerShape(16.dp)
  )
}

