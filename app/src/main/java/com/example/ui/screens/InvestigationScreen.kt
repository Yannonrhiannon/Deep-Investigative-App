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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import com.example.ai.FoiaAppealResult
import com.example.ai.FoiaAppealService
import kotlinx.coroutines.launch
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CaseStatus
import com.example.data.CorroborationLevel
import com.example.data.FoiaRequest
import com.example.data.FoiaStatus
import com.example.data.InvestigationCase
import com.example.data.SensitivityLevel
import com.example.data.TimelineEvent
import com.example.data.VeritasRepository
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

@Composable
fun InvestigationScreen(
  repository: VeritasRepository,
  modifier: Modifier = Modifier
) {
  val cases by repository.cases.collectAsState()
  var selectedCaseId by remember { mutableStateOf(cases.firstOrNull()?.id ?: "") }
  var subTab by remember { mutableStateOf(0) } // 0: Timeline, 1: FOIA Tracker, 2: New Probe

  val activeCase = cases.find { it.id == selectedCaseId } ?: cases.firstOrNull()

  Box(modifier = modifier.fillMaxSize().background(NoirBackground)) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Horizontal Cases Reel
      LazyRow(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        items(cases) { c ->
          val isSelected = c.id == activeCase?.id
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(if (isSelected) CryptCyan.copy(alpha = 0.2f) else NoirSurface)
              .border(1.dp, if (isSelected) CryptCyan else NoirBorder, RoundedCornerShape(8.dp))
              .clickable { selectedCaseId = c.id }
              .padding(horizontal = 12.dp, vertical = 8.dp)
          ) {
            Column {
              Text(
                text = c.slug,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = if (isSelected) CryptCyan else NoirTextMuted,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = c.title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) NoirTextPrimary else NoirTextSecondary,
                maxLines = 1
              )
            }
          }
        }
      }

      // Case Brief Card
      activeCase?.let { c ->
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
          colors = CardDefaults.cardColors(containerColor = NoirSurface),
          shape = RoundedCornerShape(10.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = c.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NoirTextPrimary
              )
              SensitivityBadge(level = c.sensitivity)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = c.summary,
              fontSize = 12.sp,
              color = NoirTextSecondary,
              lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                text = "BEAT: ${c.beat.uppercase()}",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = InvestigativeGold
              )
              Text(
                text = "STATUS: ${c.status.label.uppercase()}",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = CryptCyan
              )
            }
          }
        }
      }

      // Sub-Tabs
      TabRow(
        selectedTabIndex = subTab,
        containerColor = NoirSurfaceElevated,
        contentColor = CryptCyan,
        divider = {}
      ) {
        Tab(
          selected = subTab == 0,
          onClick = { subTab = 0 },
          text = { Text("TIMELINE", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        )
        Tab(
          selected = subTab == 1,
          onClick = { subTab = 1 },
          text = { Text("FOIA & APPEALS", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        )
        Tab(
          selected = subTab == 2,
          onClick = { subTab = 2 },
          text = { Text("ENTITY GRAPH", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        )
      }

      when (subTab) {
        0 -> TimelineView(repository, activeCase?.id ?: "")
        1 -> FoiaTrackerView(repository, activeCase?.id ?: "")
        2 -> EntityNetworkScreen(repository = repository, caseId = activeCase?.id ?: "case-offshore")
      }
    }
  }
}

@Composable
fun TimelineView(
  repository: VeritasRepository,
  caseId: String
) {
  val events by repository.timelineEvents.collectAsState()
  val filteredEvents = events.filter { it.caseId == caseId }
  var showAddDialog by remember { mutableStateOf(false) }

  Box(modifier = Modifier.fillMaxSize()) {
    if (filteredEvents.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text("No timeline events logged for this probe yet.", color = NoirTextMuted, fontSize = 13.sp)
      }
    } else {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        items(filteredEvents) { event ->
          TimelineEventCard(event = event)
        }
        item { Spacer(modifier = Modifier.height(80.dp)) }
      }
    }

    FloatingActionButton(
      onClick = { showAddDialog = true },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(20.dp)
        .testTag("add_timeline_event_fab"),
      containerColor = CryptCyan,
      contentColor = Color(0xFF002229)
    ) {
      Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Add, contentDescription = "Add Event")
        Spacer(modifier = Modifier.width(6.dp))
        Text("LOG EVENT", fontWeight = FontWeight.Bold, fontSize = 12.sp)
      }
    }
  }

  if (showAddDialog) {
    AddTimelineEventDialog(
      caseId = caseId,
      onDismiss = { showAddDialog = false },
      onSave = { date, title, desc, source, corroboration ->
        repository.addTimelineEvent(
          caseId = caseId,
          eventDate = date,
          title = title,
          description = desc,
          sourceAttribution = source,
          corroborationLevel = corroboration
        )
        showAddDialog = false
      }
    )
  }
}

@Composable
fun TimelineEventCard(event: TimelineEvent) {
  val (color, label) = when (event.corroborationLevel) {
    CorroborationLevel.DOCUMENTED_EVIDENCE -> Pair(ShieldGreen, "DOCUMENTED")
    CorroborationLevel.DUAL_CORROBORATED -> Pair(InvestigativeGold, "DUAL-SOURCED")
    CorroborationLevel.SINGLE_SOURCE -> Pair(CryptCyan, "SINGLE-SOURCE")
    CorroborationLevel.UNVERIFIED -> Pair(BurnRed, "UNVERIFIED")
  }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("timeline_event_${event.id}"),
    colors = CardDefaults.cardColors(containerColor = NoirSurface),
    shape = RoundedCornerShape(10.dp),
    border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Event, contentDescription = null, tint = CryptCyan, modifier = Modifier.size(14.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = event.eventDate,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = CryptCyan
          )
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.2f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
          Text(text = label, color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = event.title,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Bold,
        color = NoirTextPrimary
      )

      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = event.description,
        fontSize = 12.sp,
        color = NoirTextSecondary,
        lineHeight = 16.sp
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "ATTRIBUTION: ${event.sourceAttribution}",
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        color = NoirTextMuted
      )
    }
  }
}

@Composable
fun FoiaTrackerView(
  repository: VeritasRepository,
  caseId: String
) {
  val context = LocalContext.current
  val requests by repository.foiaRequests.collectAsState()
  val filteredRequests = requests.filter { it.caseId == caseId }
  var showAddDialog by remember { mutableStateOf(false) }
  var appealingRequest by remember { mutableStateOf<FoiaRequest?>(null) }

  Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = NoirSurface),
          shape = RoundedCornerShape(10.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.HourglassTop, contentDescription = null, tint = InvestigativeGold)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = "STATUTORY CLOCK MONITOR",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = InvestigativeGold
              )
              Text(
                text = "Federal & State FOI mandates 20 business day production response limit.",
                fontSize = 11.sp,
                color = NoirTextSecondary
              )
            }
          }
        }
      }

      items(filteredRequests) { req ->
        Card(
          modifier = Modifier.fillMaxWidth().testTag("foia_card_${req.id}"),
          colors = CardDefaults.cardColors(containerColor = NoirSurface),
          shape = RoundedCornerShape(10.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = req.trackingNumber,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = CryptCyan
              )
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(NoirSurfaceElevated)
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text(
                  text = req.status.label.uppercase(),
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (req.status == FoiaStatus.REDACTED_APPEAL) BurnRed else ShieldGreen
                )
              }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
              text = req.agencyName,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Bold,
              color = NoirTextPrimary
            )

            Text(
              text = req.subject,
              fontSize = 12.sp,
              color = NoirTextSecondary,
              lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
              text = "STATUTORY BASIS: ${req.statutoryBasis}",
              fontSize = 10.sp,
              fontFamily = FontFamily.Monospace,
              color = NoirTextMuted
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = req.notes,
                fontSize = 11.sp,
                color = InvestigativeAmber,
                modifier = Modifier.weight(1f)
              )

              Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                  onClick = { appealingRequest = req },
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (req.status == FoiaStatus.REDACTED_APPEAL) BurnRed.copy(alpha = 0.2f) else CryptCyan.copy(alpha = 0.15f),
                    contentColor = if (req.status == FoiaStatus.REDACTED_APPEAL) BurnRed else CryptCyan
                  ),
                  shape = RoundedCornerShape(6.dp),
                  modifier = Modifier.height(30.dp).testTag("appeal_button_${req.id}")
                ) {
                  Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(13.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("APPEAL WITH GEMINI", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.width(4.dp))

                IconButton(
                  onClick = {
                    val letter = """
                      FREEDOM OF INFORMATION ACT REQUEST
                      To: ${req.agencyName} - FOIA Officer
                      Subject: ${req.subject}
                      Statutory Authority: ${req.statutoryBasis}

                      Pursuant to FOIA, I hereby request copies of all records, correspondence, intake logs, and internal communications regarding the above subject.
                      As a representative of the news media, I request a fee waiver as disclosure is in the public interest.
                    """.trimIndent()

                    val share = Intent().apply {
                      action = Intent.ACTION_SEND
                      putExtra(Intent.EXTRA_TEXT, letter)
                      putExtra(Intent.EXTRA_SUBJECT, "FOIA Request: ${req.subject}")
                      type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(share, "Export FOIA Letter"))
                  }
                ) {
                  Icon(Icons.Default.Share, contentDescription = "Share", tint = CryptCyan, modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
      }
      item { Spacer(modifier = Modifier.height(80.dp)) }
    }

    FloatingActionButton(
      onClick = { showAddDialog = true },
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(20.dp)
        .testTag("draft_foia_fab"),
      containerColor = InvestigativeGold,
      contentColor = Color(0xFF261900)
    ) {
      Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Add, contentDescription = "Draft FOIA")
        Spacer(modifier = Modifier.width(6.dp))
        Text("DRAFT FOIA", fontWeight = FontWeight.Bold, fontSize = 12.sp)
      }
    }
  }

  appealingRequest?.let { req ->
    FoiaAppealDialog(
      request = req,
      onDismiss = { appealingRequest = null }
    )
  }

  if (showAddDialog) {
    AddFoiaDialog(
      caseId = caseId,
      onDismiss = { showAddDialog = false },
      onSave = { agency, subject, basis, notes ->
        repository.addFoiaRequest(
          caseId = caseId,
          agencyName = agency,
          subject = subject,
          statutoryDeadlineDays = 20,
          feeWaiverRequested = true,
          statutoryBasis = basis,
          notes = notes
        )
        showAddDialog = false
      }
    )
  }
}

@Composable
fun AddTimelineEventDialog(
  caseId: String,
  onDismiss: () -> Unit,
  onSave: (String, String, String, String, CorroborationLevel) -> Unit
) {
  var date by remember { mutableStateOf("2026-10-30") }
  var title by remember { mutableStateOf("") }
  var desc by remember { mutableStateOf("") }
  var source by remember { mutableStateOf("") }
  var corroboration by remember { mutableStateOf(CorroborationLevel.DOCUMENTED_EVIDENCE) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("LOG TIMELINE EVENT", color = CryptCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(androidx.compose.foundation.rememberScrollState())
      ) {
        OutlinedTextField(
          value = date,
          onValueChange = { date = it },
          label = { Text("Event Date (YYYY-MM-DD)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Event Headline") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_event_title")
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = desc,
          onValueChange = { desc = it },
          label = { Text("Event Fact Description") },
          modifier = Modifier.fillMaxWidth().height(80.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = source,
          onValueChange = { source = it },
          label = { Text("Source Attribution / Doc Proof") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (title.isNotBlank()) onSave(date, title, desc, source, corroboration)
        },
        colors = ButtonDefaults.buttonColors(containerColor = CryptCyan, contentColor = Color(0xFF002229))
      ) {
        Text("LOG TO CHRONOLOGY")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = NoirTextSecondary) }
    },
    containerColor = NoirSurface,
    shape = RoundedCornerShape(16.dp)
  )
}

@Composable
fun AddFoiaDialog(
  caseId: String,
  onDismiss: () -> Unit,
  onSave: (String, String, String, String) -> Unit
) {
  var agency by remember { mutableStateOf("") }
  var subject by remember { mutableStateOf("") }
  var basis by remember { mutableStateOf("5 U.S.C. § 552 (Federal FOIA)") }
  var notes by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("DRAFT PUBLIC RECORDS REQUEST", color = InvestigativeGold, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(androidx.compose.foundation.rememberScrollState())
      ) {
        OutlinedTextField(
          value = agency,
          onValueChange = { agency = it },
          label = { Text("Target Agency / Department") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_foia_agency")
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = subject,
          onValueChange = { subject = it },
          label = { Text("Scope of Records Requested") },
          modifier = Modifier.fillMaxWidth().height(80.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = basis,
          onValueChange = { basis = it },
          label = { Text("Statutory Citation") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Internal Follow-Up Notes") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (agency.isNotBlank() && subject.isNotBlank()) onSave(agency, subject, basis, notes)
        },
        colors = ButtonDefaults.buttonColors(containerColor = InvestigativeGold, contentColor = Color(0xFF261900))
      ) {
        Text("DRAFT & TRACK")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = NoirTextSecondary) }
    },
    containerColor = NoirSurface,
    shape = RoundedCornerShape(16.dp)
  )
}

@Composable
fun FoiaAppealDialog(
  request: FoiaRequest,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val appealService = remember { FoiaAppealService() }

  var agencyName by remember { mutableStateOf(request.agencyName) }
  var trackingNumber by remember { mutableStateOf(request.trackingNumber) }
  var recordsSubject by remember { mutableStateOf(request.subject) }
  var redactionContext by remember {
    mutableStateOf(
      request.notes.ifBlank {
        "Agency issued blanket withholdings over vendor payment logs claiming commercial sensitivity without demonstrating distinct foreseeable harm."
      }
    )
  }
  var citedExemptions by remember {
    mutableStateOf(
      if (request.status == FoiaStatus.REDACTED_APPEAL) "5 U.S.C. § 552(b)(4), (b)(5)" else "5 U.S.C. § 552(b)(5), (b)(7)(C)"
    )
  }

  var isGenerating by remember { mutableStateOf(false) }
  var appealResult by remember { mutableStateOf<FoiaAppealResult?>(null) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Gavel, contentDescription = null, tint = InvestigativeGold)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "FOIA STATUTORY APPEAL GENERATOR",
          color = InvestigativeGold,
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
        Text(
          text = "TRACKING: $trackingNumber • $agencyName",
          fontFamily = FontFamily.Monospace,
          fontSize = 11.sp,
          color = CryptCyan,
          fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = redactionContext,
          onValueChange = { redactionContext = it },
          label = { Text("Nature of Redaction / Withholding") },
          modifier = Modifier.fillMaxWidth().height(90.dp).testTag("appeal_redaction_context_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = citedExemptions,
          onValueChange = { citedExemptions = it },
          label = { Text("Agency Cited Exemptions (e.g. b(4), b(5), b(7))") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("appeal_exemptions_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Statutory Standard Guidance Banner
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = NoirSurfaceElevated),
          shape = RoundedCornerShape(8.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, ShieldGreen.copy(alpha = 0.4f))
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text(
              text = "STATUTORY STANDARD INVOKED",
              fontSize = 10.sp,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Bold,
              color = ShieldGreen
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "• 5 U.S.C. § 552(a)(8)(A) Foreseeable Harm Standard (FOIA Improvement Act 2016)\n• Mandatory disclosure of reasonably segregable portions\n• Demand for itemized Vaughn Index justification",
              fontSize = 10.sp,
              color = NoirTextMuted,
              lineHeight = 14.sp
            )
          }
        }

        errorMessage?.let { err ->
          Spacer(modifier = Modifier.height(8.dp))
          Text(text = err, color = BurnRed, fontSize = 11.sp)
        }

        appealResult?.let { res ->
          Spacer(modifier = Modifier.height(12.dp))

          // Cited Precedents
          Text(
            text = "CITED LEGAL PRECEDENTS",
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = InvestigativeGold
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            res.citedPrecedents.forEach { p ->
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(InvestigativeGold.copy(alpha = 0.15f))
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text(text = p, color = InvestigativeGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Statutory Grounds
          Text(
            text = "STATUTORY GROUNDS FOR DISCLOSURE",
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = CryptCyan
          )
          Spacer(modifier = Modifier.height(4.dp))
          res.statutoryGrounds.forEach { g ->
            Text("• $g", fontSize = 11.sp, color = NoirTextPrimary, modifier = Modifier.padding(vertical = 1.dp))
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Generated Appeal Letter Text Box
          Text(
            text = "ADMINISTRATIVE APPEAL LETTER",
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = NoirTextSecondary
          )
          Spacer(modifier = Modifier.height(4.dp))

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(200.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(CipherMonospaceBg)
              .border(1.dp, NoirBorder, RoundedCornerShape(8.dp))
              .padding(10.dp)
              .verticalScroll(rememberScrollState())
          ) {
            Text(
              text = res.appealLetterText,
              fontFamily = FontFamily.Monospace,
              fontSize = 10.sp,
              color = NoirTextPrimary,
              lineHeight = 15.sp
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          Button(
            onClick = {
              val shareIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, res.appealLetterText)
                putExtra(Intent.EXTRA_SUBJECT, "Administrative Appeal: FOIA Docket ${res.trackingNumber}")
                type = "text/plain"
              }
              context.startActivity(Intent.createChooser(shareIntent, "Transmit Formal Appeal"))
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NoirSurfaceElevated, contentColor = CryptCyan)
          ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("TRANSMIT / SHARE APPEAL LETTER", fontSize = 11.sp)
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          isGenerating = true
          errorMessage = null
          coroutineScope.launch {
            try {
              val res = appealService.analyzeRedactionsAndGenerateAppeal(
                agencyName = agencyName,
                trackingNumber = trackingNumber,
                recordsSubject = recordsSubject,
                redactionContext = redactionContext,
                citedExemptions = citedExemptions
              )
              appealResult = res
            } catch (e: Exception) {
              errorMessage = "Appellate drafting failed: ${e.message}"
            } finally {
              isGenerating = false
            }
          }
        },
        enabled = !isGenerating,
        colors = ButtonDefaults.buttonColors(containerColor = InvestigativeGold, contentColor = Color(0xFF261900)),
        modifier = Modifier.testTag("generate_appeal_submit_button")
      ) {
        if (isGenerating) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color(0xFF261900), strokeWidth = 2.dp)
          Spacer(modifier = Modifier.width(6.dp))
          Text("ANALYZING EXEMPTIONS...", fontSize = 11.sp)
        } else {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("GENERATE APPEAL (GEMINI)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close", color = NoirTextSecondary) }
    },
    containerColor = NoirSurface,
    shape = RoundedCornerShape(16.dp)
  )
}
