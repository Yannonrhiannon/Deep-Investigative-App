package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EntityNodeType
import com.example.data.NetworkEntity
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

private fun EntityNodeType.badgeColor(): Color = when (this) {
  EntityNodeType.SHELL_COMPANY -> BurnRed
  EntityNodeType.OFFICIAL -> InvestigativeGold
  EntityNodeType.BANK_ACCOUNT -> ShieldGreen
  EntityNodeType.AGENCY -> CryptCyan
  EntityNodeType.NOMINEE -> InvestigativeAmber
}

@Composable
fun EntityNetworkScreen(
  repository: VeritasRepository,
  caseId: String,
  modifier: Modifier = Modifier
) {
  val allEntities by repository.networkEntities.collectAsState()
  val allRelations by repository.entityRelations.collectAsState()

  val entities = allEntities.filter { it.caseId == caseId }
  val relations = allRelations.filter { it.caseId == caseId }

  var selectedEntityId by remember(caseId, entities) {
    mutableStateOf(entities.firstOrNull()?.id ?: "")
  }
  var showAddDialog by remember { mutableStateOf(false) }
  var showLinkDialog by remember { mutableStateOf(false) }

  val activeEntity = entities.find { it.id == selectedEntityId } ?: entities.firstOrNull()
  val connectedRelations = relations.filter { it.fromId == activeEntity?.id || it.toId == activeEntity?.id }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(NoirBackground)
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      // Header Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth().testTag("network_header_card"),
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
              Icon(Icons.Default.Hub, contentDescription = null, tint = CryptCyan, modifier = Modifier.size(26.dp))
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "SHELL COMPANY & ENTITY NETWORK",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = NoirTextPrimary,
                  letterSpacing = 1.sp
                )
                Text(
                  text = "${entities.size} Encrypted Entities • ${relations.size} Mapped Edges",
                  fontSize = 11.sp,
                  color = InvestigativeGold
                )
              }
            }

            if (entities.size >= 2) {
              OutlinedButton(
                onClick = { showLinkDialog = true },
                border = androidx.compose.foundation.BorderStroke(1.dp, CryptCyan.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.testTag("link_entities_button")
              ) {
                Icon(Icons.Default.Link, contentDescription = "Link Entities", tint = CryptCyan, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("LINK", fontSize = 10.sp, color = CryptCyan, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      if (entities.isEmpty()) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NoirSurface),
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, NoirBorder)
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Icon(Icons.Default.Hub, contentDescription = null, tint = NoirTextMuted, modifier = Modifier.size(36.dp))
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "No shell entities or financial nodes mapped for this probe yet.",
                color = NoirTextSecondary,
                fontSize = 12.sp
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Tap MAP ENTITY below to persist encrypted nodes in SQLite.",
                color = NoirTextMuted,
                fontSize = 11.sp
              )
            }
          }
        }
      } else {
        // Automated Anomaly Alert when cyclic/kickback path is detected
        if (relations.isNotEmpty()) {
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = BurnRed.copy(alpha = 0.1f)),
              shape = RoundedCornerShape(10.dp),
              border = androidx.compose.foundation.BorderStroke(1.dp, BurnRed.copy(alpha = 0.5f))
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = BurnRed, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text(
                    text = "ENCRYPTED GRAPH PERSISTED AT REST (AES-256-GCM)",
                    color = BurnRed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                  )
                  Text(
                    text = "${entities.size} entities and ${relations.size} money/control flows stored in Room SQLite.",
                    color = NoirTextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                  )
                }
              }
            }
          }
        }

        // Interactive Entity Selector Strip
        item {
          Text(
            text = "MAPPED ENTITIES (SELECT TO TRACE CONNECTIONS):",
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            color = CryptCyan,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(8.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(entities) { ent ->
              val isSelected = ent.id == activeEntity?.id
              val entColor = ent.type.badgeColor()
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(if (isSelected) entColor.copy(alpha = 0.25f) else NoirSurface)
                  .border(1.dp, if (isSelected) entColor else NoirBorder, RoundedCornerShape(8.dp))
                  .clickable { selectedEntityId = ent.id }
                  .padding(horizontal = 12.dp, vertical = 8.dp)
              ) {
                Column {
                  Text(
                    text = ent.type.label.uppercase(),
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    color = entColor,
                    fontWeight = FontWeight.Bold
                  )
                  Text(
                    text = ent.name,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) NoirTextPrimary else NoirTextSecondary,
                    maxLines = 1
                  )
                }
              }
            }
          }
        }

        // Selected Entity Detail Card
        activeEntity?.let { ent ->
          val entColor = ent.type.badgeColor()
          item {
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = NoirSurface),
              shape = RoundedCornerShape(12.dp),
              border = androidx.compose.foundation.BorderStroke(1.dp, entColor.copy(alpha = 0.5f))
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    val icon = when (ent.type) {
                      EntityNodeType.SHELL_COMPANY -> Icons.Default.Apartment
                      EntityNodeType.OFFICIAL -> Icons.Default.Person
                      EntityNodeType.BANK_ACCOUNT -> Icons.Default.AccountBalance
                      EntityNodeType.AGENCY -> Icons.Default.Public
                      EntityNodeType.NOMINEE -> Icons.Default.Person
                    }
                    Icon(icon, contentDescription = null, tint = entColor, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(ent.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NoirTextPrimary)
                  }

                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(4.dp))
                      .background(entColor.copy(alpha = 0.2f))
                      .padding(horizontal = 6.dp, vertical = 2.dp)
                  ) {
                    Text(ent.jurisdiction, color = entColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                  }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(ent.notes, fontSize = 12.sp, color = NoirTextSecondary)

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                  text = "INTERCONNECTED RELATIONSHIPS & MONEY FLOWS (${connectedRelations.size}):",
                  fontSize = 10.sp,
                  fontFamily = FontFamily.Monospace,
                  color = InvestigativeGold,
                  fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))

                connectedRelations.forEach { rel ->
                  val fromEntity = entities.find { it.id == rel.fromId }?.name ?: "Unknown"
                  val toEntity = entities.find { it.id == rel.toId }?.name ?: "Unknown"

                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(vertical = 3.dp)
                      .background(CipherMonospaceBg, RoundedCornerShape(6.dp))
                      .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "$fromEntity → $toEntity",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NoirTextPrimary
                      )
                      Text(
                        text = rel.relationType,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CryptCyan
                      )
                    }

                    if (rel.transactionAmount != null) {
                      Box(
                        modifier = Modifier
                          .clip(RoundedCornerShape(4.dp))
                          .background(ShieldGreen.copy(alpha = 0.2f))
                          .padding(horizontal = 6.dp, vertical = 2.dp)
                      ) {
                        Text(
                          text = rel.transactionAmount,
                          color = ShieldGreen,
                          fontFamily = FontFamily.Monospace,
                          fontSize = 11.sp,
                          fontWeight = FontWeight.Bold
                        )
                      }
                    }
                  }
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
        .testTag("add_entity_fab"),
      containerColor = CryptCyan,
      contentColor = Color(0xFF002229)
    ) {
      Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Add, contentDescription = "Add Entity")
        Spacer(modifier = Modifier.width(6.dp))
        Text("MAP ENTITY", fontWeight = FontWeight.Bold, fontSize = 12.sp)
      }
    }
  }

  if (showAddDialog) {
    AddEntityDialog(
      onDismiss = { showAddDialog = false },
      onSave = { name, type, jurisdiction, notes ->
        val created = repository.addNetworkEntity(caseId, name, type, jurisdiction, notes)
        selectedEntityId = created.id
        showAddDialog = false
      }
    )
  }

  if (showLinkDialog && entities.size >= 2) {
    LinkEntitiesDialog(
      entities = entities,
      onDismiss = { showLinkDialog = false },
      onSave = { fromId, toId, relationType, amount ->
        repository.addEntityRelation(caseId, fromId, toId, relationType, amount)
        showLinkDialog = false
      }
    )
  }
}

@Composable
fun AddEntityDialog(
  onDismiss: () -> Unit,
  onSave: (String, EntityNodeType, String, String) -> Unit
) {
  var name by remember { mutableStateOf("") }
  var type by remember { mutableStateOf(EntityNodeType.SHELL_COMPANY) }
  var jurisdiction by remember { mutableStateOf("BVI / Offshore") }
  var notes by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("MAP INVESTIGATIVE ENTITY", color = CryptCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Entity Name (Company / Official)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_entity_name_input")
        )
        Spacer(modifier = Modifier.height(8.dp))

        Text("Entity Classification:", fontSize = 11.sp, color = NoirTextSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          EntityNodeType.values().forEach { nodeType ->
            val selected = type == nodeType
            val chipColor = nodeType.badgeColor()
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (selected) chipColor.copy(alpha = 0.2f) else NoirSurfaceElevated)
                .border(1.dp, if (selected) chipColor else NoirBorder, RoundedCornerShape(6.dp))
                .clickable { type = nodeType }
                .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
              Text(
                text = nodeType.label,
                fontSize = 10.sp,
                color = if (selected) chipColor else NoirTextMuted,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = jurisdiction,
          onValueChange = { jurisdiction = it },
          label = { Text("Jurisdiction / Registry") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Investigative Notes & Evidence References") },
          modifier = Modifier.fillMaxWidth().height(80.dp)
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { if (name.isNotBlank()) onSave(name, type, jurisdiction, notes) },
        colors = ButtonDefaults.buttonColors(containerColor = CryptCyan, contentColor = Color(0xFF002229)),
        modifier = Modifier.testTag("save_entity_button")
      ) {
        Text("MAP TO GRAPH")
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
fun LinkEntitiesDialog(
  entities: List<NetworkEntity>,
  onDismiss: () -> Unit,
  onSave: (String, String, String, String?) -> Unit
) {
  var fromId by remember { mutableStateOf(entities.first().id) }
  var toId by remember { mutableStateOf(entities.getOrNull(1)?.id ?: entities.first().id) }
  var relationType by remember { mutableStateOf("Wire Transfer Execution") }
  var amount by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("LINK ENTITIES & MONEY FLOW", color = CryptCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
        Text("Origin Entity:", fontSize = 11.sp, color = NoirTextSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          entities.forEach { ent ->
            val selected = fromId == ent.id
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (selected) CryptCyan.copy(alpha = 0.2f) else NoirSurfaceElevated)
                .border(1.dp, if (selected) CryptCyan else NoirBorder, RoundedCornerShape(6.dp))
                .clickable { fromId = ent.id }
                .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
              Text(ent.name, fontSize = 10.sp, color = if (selected) CryptCyan else NoirTextMuted)
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text("Destination Entity:", fontSize = 11.sp, color = NoirTextSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          entities.forEach { ent ->
            val selected = toId == ent.id
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (selected) InvestigativeGold.copy(alpha = 0.2f) else NoirSurfaceElevated)
                .border(1.dp, if (selected) InvestigativeGold else NoirBorder, RoundedCornerShape(6.dp))
                .clickable { toId = ent.id }
                .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
              Text(ent.name, fontSize = 10.sp, color = if (selected) InvestigativeGold else NoirTextMuted)
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = relationType,
          onValueChange = { relationType = it },
          label = { Text("Relationship / Control Role") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = amount,
          onValueChange = { amount = it },
          label = { Text("Transaction Amount (optional, e.g. $250,000)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (fromId != toId && relationType.isNotBlank()) {
            onSave(fromId, toId, relationType, amount.takeIf { it.isNotBlank() })
          }
        },
        enabled = fromId != toId && relationType.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = CryptCyan, contentColor = Color(0xFF002229))
      ) {
        Text("PERSIST LINK")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = NoirTextSecondary) }
    },
    containerColor = NoirSurface,
    shape = RoundedCornerShape(16.dp)
  )
}
