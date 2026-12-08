package com.example.data.sql

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "investigation_cases",
  indices = [Index(value = ["lastUpdated"])]
)
data class InvestigationCaseEntity(
  @PrimaryKey val id: String,
  val title: String,
  val slug: String,
  val summary: String,
  val beat: String,
  val sensitivity: String,
  val status: String,
  val lastUpdated: Long
)

@Entity(
  tableName = "vault_documents",
  indices = [Index(value = ["caseId"]), Index(value = ["timestamp"])]
)
data class VaultDocumentEntity(
  @PrimaryKey val id: String,
  val caseId: String,
  val title: String,
  val fileName: String,
  val encryptedFileName: String,
  val mimeType: String,
  val fileSize: Long,
  val sha256Checksum: String,
  val classification: String,
  val notes: String,
  val timestamp: Long
)

@Entity(tableName = "whistleblower_sources")
data class WhistleblowerSourceEntity(
  @PrimaryKey val id: String,
  val codeName: String,
  val organization: String,
  val clearanceLevel: String,
  val contactProtocol: String,
  val pgpKeyFingerprint: String,
  val pgpPublicKey: String,
  val verificationScore: Int,
  val notes: String,
  val lastContactDate: String
)

@Entity(
  tableName = "encrypted_dispatches",
  indices = [Index(value = ["timestamp"])]
)
data class EncryptedDispatchEntity(
  @PrimaryKey val id: String,
  val senderName: String,
  val recipientName: String,
  val direction: String,
  val armoredCiphertext: String,
  val recipientFingerprint: String,
  val timestamp: Long,
  val isBurnAfterReading: Boolean = false,
  val isBurned: Boolean = false
)

@Entity(
  tableName = "foia_requests",
  indices = [Index(value = ["caseId"])]
)
data class FoiaRequestEntity(
  @PrimaryKey val id: String,
  val caseId: String,
  val agencyName: String,
  val subject: String,
  val trackingNumber: String,
  val statutoryDeadlineDays: Int,
  val dateSubmitted: Long,
  val feeWaiverRequested: Boolean,
  val status: String,
  val statutoryBasis: String,
  val notes: String
)

@Entity(
  tableName = "timeline_events",
  indices = [Index(value = ["caseId", "eventDate"])]
)
data class TimelineEventEntity(
  @PrimaryKey val id: String,
  val caseId: String,
  val eventDate: String,
  val title: String,
  val description: String,
  val sourceAttribution: String,
  val corroborationLevel: String,
  val documentHashRef: String? = null
)

@Entity(
  tableName = "pre_publication_audits",
  indices = [Index(value = ["caseId"])]
)
data class PrePublicationAuditEntity(
  @PrimaryKey val id: String,
  val caseId: String,
  val headline: String,
  val storyDraft: String,
  val ruleOfTwoSourcesVerified: Boolean,
  val rightOfReplySent: Boolean,
  val rightOfReplyDeadline: String,
  val defamatoryWordingAuditPassed: Boolean,
  val primaryDocsSecured: Boolean,
  val legalCouncilCleared: Boolean,
  val auditNotes: String
)

@Entity(
  tableName = "network_entities",
  indices = [Index(value = ["caseId"])]
)
data class NetworkEntitySqlEntity(
  @PrimaryKey val id: String,
  val caseId: String,
  val name: String,
  val entityType: String,
  val jurisdiction: String,
  val notes: String
)

@Entity(
  tableName = "entity_relations",
  indices = [Index(value = ["caseId"]), Index(value = ["fromId"]), Index(value = ["toId"])]
)
data class EntityRelationSqlEntity(
  @PrimaryKey val id: String,
  val caseId: String,
  val fromId: String,
  val toId: String,
  val relationType: String,
  val transactionAmount: String? = null
)


@Entity(
  tableName = "network_entities",
  indices = [Index(value = ["caseId"])]
)
data class NetworkEntitySqlEntity(
  @PrimaryKey val id: String,
  val caseId: String,
  val name: String,
  val entityType: String,
  val jurisdiction: String,
  val notes: String
)

@Entity(
  tableName = "entity_relations",
  indices = [Index(value = ["caseId"]), Index(value = ["fromId"]), Index(value = ["toId"])]
)
data class EntityRelationSqlEntity(
  @PrimaryKey val id: String,
  val caseId: String,
  val fromId: String,
  val toId: String,
  val relationType: String,
  val transactionAmount: String? = null
)

