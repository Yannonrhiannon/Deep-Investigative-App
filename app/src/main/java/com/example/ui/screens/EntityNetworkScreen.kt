package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Hub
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

enum class EntityType(val label: String, val color: Color) {
  SHELL_COMPANY("Shell Company", BurnRed),
  OFFICIAL("Public Official", InvestigativeGold),
  BANK_ACCOUNT("Offshore Account", ShieldGreen),
  AGENCY("Government Body", CryptCyan),
  NOMINEE("Nominee Director", InvestigativeAmber)
}

data class NetworkEntity(
  val id: String,
  val name: String,
  val type: EntityType,
  val jurisdiction: String,
  val notes: String
)

data class EntityRelation(
  val fromId: String,
  val toId: String,
  val relationType: String,
  val transactionAmount: String? = null
)

@Composable
fun EntityNetworkScreen(
  modifier: Modifier = Modifier
) {
  var entities by remember {
    mutableStateOf(
      listOf(
        NetworkEntity("e1", "Blue Harbor Investments Ltd", EntityType.SHELL_COMPANY, "British Virgin Islands", "Registered nominee company BVI #984210"),
        NetworkEntity("e2", "Mayor Marcus Vance", EntityType.OFFICIAL, "Harbor City", "Approved $48M port dredging tender without commission vote"),
        NetworkEntity("e3", "Canton Trust Escrow Acct", EntityType.BANK_ACCOUNT, "Zurich / Switzerland", "Routing account receiving $2.45M 48h before tender award"),
        NetworkEntity("e4", "Elena Rostova (Nominee)", EntityType.NOMINEE, "Cyprus", "Acts as sole director for 14 registered shell corporations"),
        NetworkEntity("e5", "Harbor City Port Authority", EntityType.AGENCY, "Municipal Government", "Tender issuing public commission")
      )
    )
  }

  var relations by remember {
    mutableStateOf(
      listOf(
        EntityRelation("e2", "e5", "Presides Over Commission"),
        EntityRelation("e5", "e1", "Awarded Dredging Tender", "$48,000,000"),
        EntityRelation("e1", "e3", "Wire Transfer Execution", "$2,450,000"),
        EntityRelation("e4", "e1", "Nominee Director Representation"),
        EntityRelation("e3", "e2", "Beneficial Kickback Flow", "$2,450,000")
      )
    )
  }

  var selectedEntityId by remember { mutableStateOf("e1") }
  var showAddDialog by remember { mutableStateOf(false) }

  val activeEntity = entities.find { it.id == selectedEntityId } ?: entities.firstOrNull()
  val connectedRelations = relations.filter { it.fromId == selectedEntityId || it.toId == selectedEntityId }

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
            verticalAlignment = Alignment.CenterVertically
          ) {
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
                text = "${entities.size} Mapped Entities • Circular Transaction & Nominee Link Analysis",
                fontSize = 11.sp,
                color = InvestigativeGold
              )
            }
          }
        }
      }

      // Automated Anomaly Alert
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
                text = "CIRCULAR BENEFICIAL KICKBACK LOOP DETECTED",
                color = BurnRed,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
              )
              Text(
                text = "Port Commission → Blue Harbor BVI → Zurich Escrow → Mayor Vance ($2.45M cleared 48 hours pre-tender).",
                color = NoirTextSecondary,
                fontSize = 11.sp,
                lineHeight = 15.sp
              )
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
            val isSelected = ent.id == selectedEntityId
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (isSelected) ent.type.color.copy(alpha = 0.25f) else NoirSurface)
                .border(1.dp, if (isSelected) ent.type.color else NoirBorder, RoundedCornerShape(8.dp))
                .clickable { selectedEntityId = ent.id }
                .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
              Column {
                Text(
                  text = ent.type.label.uppercase(),
                  fontSize = 9.sp,
                  fontFamily = FontFamily.Monospace,
                  color = ent.type.color,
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
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = NoirSurface),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, ent.type.color.copy(alpha = 0.5f))
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  val icon = when (ent.type) {
                    EntityType.SHELL_COMPANY -> Icons.Default.Apartment
                    EntityType.OFFICIAL -> Icons.Default.Person
                    EntityType.BANK_ACCOUNT -> Icons.Default.AccountBalance
                    EntityType.AGENCY -> Icons.Default.Public
                    EntityType.NOMINEE -> Icons.Default.Person
                  }
                  Icon(icon, contentDescription = null, tint = ent.type.color, modifier = Modifier.size(20.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(ent.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NoirTextPrimary)
                }

                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(ent.type.color.copy(alpha = 0.2f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                  Text(ent.jurisdiction, color = ent.type.color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
        val newId = "e${entities.size + 1}"
        entities = entities + NetworkEntity(newId, name, type, jurisdiction, notes)
        selectedEntityId = newId
        showAddDialog = false
      }
    )
  }
}

@Composable
fun AddEntityDialog(
  onDismiss: () -> Unit,
  onSave: (String, EntityType, String, String) -> Unit
) {
  var name by remember { mutableStateOf("") }
  var type by remember { mutableStateOf(EntityType.SHELL_COMPANY) }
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
        colors = ButtonDefaults.buttonColors(containerColor = CryptCyan, contentColor = Color(0xFF002229))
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
