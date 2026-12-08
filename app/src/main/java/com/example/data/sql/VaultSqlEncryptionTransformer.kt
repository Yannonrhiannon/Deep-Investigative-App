package com.example.data.sql

import com.example.crypto.CryptoEngine
import com.example.data.CaseStatus
import com.example.data.CorroborationLevel
import com.example.data.DispatchDirection
import com.example.data.EncryptedDispatch
import com.example.data.EntityNodeType
import com.example.data.EntityRelation
import com.example.data.FoiaRequest
import com.example.data.FoiaStatus
import com.example.data.InvestigationCase
import com.example.data.NetworkEntity
import com.example.data.PrePublicationAudit
import com.example.data.SensitivityLevel
import com.example.data.TimelineEvent
import com.example.data.VaultDocument
import com.example.data.WhistleblowerSource
import javax.crypto.SecretKey

/**
 * Encrypts sensitive fields with AES-256-GCM before persisting into SQLite,
 * and transparently decrypts them in-memory when the vault is unlocked.
 */
object VaultSqlEncryptionTransformer {

  private fun enc(value: String, masterKey: SecretKey): String =
    CryptoEngine.encryptStringToBase64(value, masterKey)

  private fun dec(cipherText: String, masterKey: SecretKey, fallback: String = "[ENCRYPTED]"): String {
    return try {
      CryptoEngine.decryptStringFromBase64(cipherText, masterKey)
    } catch (_: Exception) {
      fallback
    }
  }

  private inline fun <reified T : Enum<T>> safeEnum(name: String, default: T): T {
    return enumValues<T>().firstOrNull { it.name == name } ?: default
  }

  // --- InvestigationCase ---
  fun toEntity(model: InvestigationCase, key: SecretKey): InvestigationCaseEntity =
    InvestigationCaseEntity(
      id = model.id,
      title = enc(model.title, key),
      slug = model.slug,
      summary = enc(model.summary, key),
      beat = model.beat,
      sensitivity = model.sensitivity.name,
      status = model.status.name,
      lastUpdated = model.lastUpdated
    )

  fun toModel(entity: InvestigationCaseEntity, key: SecretKey): InvestigationCase =
    InvestigationCase(
      id = entity.id,
      title = dec(entity.title, key),
      slug = entity.slug,
      summary = dec(entity.summary, key),
      beat = entity.beat,
      sensitivity = safeEnum(entity.sensitivity, SensitivityLevel.CONFIDENTIAL),
      status = safeEnum(entity.status, CaseStatus.ACTIVE_PROBE),
      lastUpdated = entity.lastUpdated
    )

  // --- VaultDocument ---
  fun toEntity(model: VaultDocument, key: SecretKey): VaultDocumentEntity =
    VaultDocumentEntity(
      id = model.id,
      caseId = model.caseId,
      title = enc(model.title, key),
      fileName = enc(model.fileName, key),
      encryptedFileName = model.encryptedFileName,
      mimeType = model.mimeType,
      fileSize = model.fileSize,
      sha256Checksum = model.sha256Checksum,
      classification = model.classification.name,
      notes = enc(model.notes, key),
      timestamp = model.timestamp
    )

  fun toModel(entity: VaultDocumentEntity, key: SecretKey): VaultDocument =
    VaultDocument(
      id = entity.id,
      caseId = entity.caseId,
      title = dec(entity.title, key),
      fileName = dec(entity.fileName, key, "encrypted_blob.bin"),
      encryptedFileName = entity.encryptedFileName,
      mimeType = entity.mimeType,
      fileSize = entity.fileSize,
      sha256Checksum = entity.sha256Checksum,
      classification = safeEnum(entity.classification, SensitivityLevel.CONFIDENTIAL),
      notes = dec(entity.notes, key),
      timestamp = entity.timestamp
    )

  // --- WhistleblowerSource ---
  fun toEntity(model: WhistleblowerSource, key: SecretKey): WhistleblowerSourceEntity =
    WhistleblowerSourceEntity(
      id = model.id,
      codeName = enc(model.codeName, key),
      organization = enc(model.organization, key),
      clearanceLevel = model.clearanceLevel.name,
      contactProtocol = enc(model.contactProtocol, key),
      pgpKeyFingerprint = model.pgpKeyFingerprint,
      pgpPublicKey = enc(model.pgpPublicKey, key),
      verificationScore = model.verificationScore,
      notes = enc(model.notes, key),
      lastContactDate = enc(model.lastContactDate, key)
    )

  fun toModel(entity: WhistleblowerSourceEntity, key: SecretKey): WhistleblowerSource =
    WhistleblowerSource(
      id = entity.id,
      codeName = dec(entity.codeName, key),
      organization = dec(entity.organization, key),
      clearanceLevel = safeEnum(entity.clearanceLevel, SensitivityLevel.CONFIDENTIAL),
      contactProtocol = dec(entity.contactProtocol, key),
      pgpKeyFingerprint = entity.pgpKeyFingerprint,
      pgpPublicKey = dec(entity.pgpPublicKey, key, ""),
      verificationScore = entity.verificationScore,
      notes = dec(entity.notes, key),
      lastContactDate = dec(entity.lastContactDate, key, "Unknown")
    )

  // --- EncryptedDispatch ---
  fun toEntity(model: EncryptedDispatch, key: SecretKey): EncryptedDispatchEntity =
    EncryptedDispatchEntity(
      id = model.id,
      senderName = enc(model.senderName, key),
      recipientName = enc(model.recipientName, key),
      direction = model.direction.name,
      armoredCiphertext = model.armoredCiphertext,
      recipientFingerprint = model.recipientFingerprint,
      timestamp = model.timestamp,
      isBurnAfterReading = model.isBurnAfterReading,
      isBurned = model.isBurned
    )

  fun toModel(entity: EncryptedDispatchEntity, key: SecretKey): EncryptedDispatch =
    EncryptedDispatch(
      id = entity.id,
      senderName = dec(entity.senderName, key),
      recipientName = dec(entity.recipientName, key),
      direction = safeEnum(entity.direction, DispatchDirection.OUTGOING),
      armoredCiphertext = entity.armoredCiphertext,
      recipientFingerprint = entity.recipientFingerprint,
      timestamp = entity.timestamp,
      isBurnAfterReading = entity.isBurnAfterReading,
      isBurned = entity.isBurned
    )

  // --- FoiaRequest ---
  fun toEntity(model: FoiaRequest, key: SecretKey): FoiaRequestEntity =
    FoiaRequestEntity(
      id = model.id,
      caseId = model.caseId,
      agencyName = enc(model.agencyName, key),
      subject = enc(model.subject, key),
      trackingNumber = model.trackingNumber,
      statutoryDeadlineDays = model.statutoryDeadlineDays,
      dateSubmitted = model.dateSubmitted,
      feeWaiverRequested = model.feeWaiverRequested,
      status = model.status.name,
      statutoryBasis = enc(model.statutoryBasis, key),
      notes = enc(model.notes, key)
    )

  fun toModel(entity: FoiaRequestEntity, key: SecretKey): FoiaRequest =
    FoiaRequest(
      id = entity.id,
      caseId = entity.caseId,
      agencyName = dec(entity.agencyName, key),
      subject = dec(entity.subject, key),
      trackingNumber = entity.trackingNumber,
      statutoryDeadlineDays = entity.statutoryDeadlineDays,
      dateSubmitted = entity.dateSubmitted,
      feeWaiverRequested = entity.feeWaiverRequested,
      status = safeEnum(entity.status, FoiaStatus.SUBMITTED),
      statutoryBasis = dec(entity.statutoryBasis, key),
      notes = dec(entity.notes, key)
    )

  // --- TimelineEvent ---
  fun toEntity(model: TimelineEvent, key: SecretKey): TimelineEventEntity =
    TimelineEventEntity(
      id = model.id,
      caseId = model.caseId,
      eventDate = model.eventDate,
      title = enc(model.title, key),
      description = enc(model.description, key),
      sourceAttribution = enc(model.sourceAttribution, key),
      corroborationLevel = model.corroborationLevel.name,
      documentHashRef = model.documentHashRef
    )

  fun toModel(entity: TimelineEventEntity, key: SecretKey): TimelineEvent =
    TimelineEvent(
      id = entity.id,
      caseId = entity.caseId,
      eventDate = entity.eventDate,
      title = dec(entity.title, key),
      description = dec(entity.description, key),
      sourceAttribution = dec(entity.sourceAttribution, key),
      corroborationLevel = safeEnum(entity.corroborationLevel, CorroborationLevel.UNVERIFIED),
      documentHashRef = entity.documentHashRef
    )

  // --- PrePublicationAudit ---
  fun toEntity(model: PrePublicationAudit, key: SecretKey): PrePublicationAuditEntity =
    PrePublicationAuditEntity(
      id = model.id,
      caseId = model.caseId,
      headline = enc(model.headline, key),
      storyDraft = enc(model.storyDraft, key),
      ruleOfTwoSourcesVerified = model.ruleOfTwoSourcesVerified,
      rightOfReplySent = model.rightOfReplySent,
      rightOfReplyDeadline = enc(model.rightOfReplyDeadline, key),
      defamatoryWordingAuditPassed = model.defamatoryWordingAuditPassed,
      primaryDocsSecured = model.primaryDocsSecured,
      legalCouncilCleared = model.legalCouncilCleared,
      auditNotes = enc(model.auditNotes, key)
    )

  fun toModel(entity: PrePublicationAuditEntity, key: SecretKey): PrePublicationAudit =
    PrePublicationAudit(
      id = entity.id,
      caseId = entity.caseId,
      headline = dec(entity.headline, key),
      storyDraft = dec(entity.storyDraft, key),
      ruleOfTwoSourcesVerified = entity.ruleOfTwoSourcesVerified,
      rightOfReplySent = entity.rightOfReplySent,
      rightOfReplyDeadline = dec(entity.rightOfReplyDeadline, key),
      defamatoryWordingAuditPassed = entity.defamatoryWordingAuditPassed,
      primaryDocsSecured = entity.primaryDocsSecured,
      legalCouncilCleared = entity.legalCouncilCleared,
      auditNotes = dec(entity.auditNotes, key)
    )

  // --- NetworkEntity ---
  fun toEntity(model: NetworkEntity, key: SecretKey): NetworkEntitySqlEntity =
    NetworkEntitySqlEntity(
      id = model.id,
      caseId = model.caseId,
      name = enc(model.name, key),
      entityType = model.type.name,
      jurisdiction = enc(model.jurisdiction, key),
      notes = enc(model.notes, key)
    )

  fun toModel(entity: NetworkEntitySqlEntity, key: SecretKey): NetworkEntity =
    NetworkEntity(
      id = entity.id,
      caseId = entity.caseId,
      name = dec(entity.name, key),
      type = safeEnum(entity.entityType, EntityNodeType.SHELL_COMPANY),
      jurisdiction = dec(entity.jurisdiction, key),
      notes = dec(entity.notes, key)
    )

  // --- EntityRelation ---
  fun toEntity(model: EntityRelation, key: SecretKey): EntityRelationSqlEntity =
    EntityRelationSqlEntity(
      id = model.id,
      caseId = model.caseId,
      fromId = model.fromId,
      toId = model.toId,
      relationType = enc(model.relationType, key),
      transactionAmount = model.transactionAmount?.let { enc(it, key) }
    )

  fun toModel(entity: EntityRelationSqlEntity, key: SecretKey): EntityRelation =
    EntityRelation(
      id = entity.id,
      caseId = entity.caseId,
      fromId = entity.fromId,
      toId = entity.toId,
      relationType = dec(entity.relationType, key),
      transactionAmount = entity.transactionAmount?.let { dec(it, key) }
    )
}
