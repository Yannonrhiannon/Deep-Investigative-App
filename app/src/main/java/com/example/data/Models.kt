package com.example.data

enum class SensitivityLevel(val label: String, val levelCode: String) {
  CONFIDENTIAL("Confidential", "LVL-1"),
  SECRET("Secret", "LVL-2"),
  TOP_SECRET("Top Secret // Whistleblower", "LVL-3")
}

enum class CaseStatus(val label: String) {
  ACTIVE_PROBE("Active Probe"),
  SOURCE_VETTING("Source Vetting"),
  EVIDENCE_ANALYSIS("Evidence Analysis"),
  PRE_PUBLICATION("Pre-Publication Scrub"),
  FILED_FOIA("FOIA Pending"),
  ARCHIVED("Archived Vault")
}

enum class DispatchDirection {
  OUTGOING,
  INCOMING
}

enum class FoiaStatus(val label: String) {
  DRAFT("Drafting Request"),
  SUBMITTED("Submitted to Agency"),
  ACKNOWLEDGED("Agency Acknowledged"),
  UNDER_REVIEW("Records Processing"),
  REDACTED_APPEAL("Redactions Contested"),
  FULFILLED("Records Produced")
}

enum class CorroborationLevel(val label: String) {
  UNVERIFIED("Unverified Tip"),
  SINGLE_SOURCE("Single Source (Uncorroborated)"),
  DUAL_CORROBORATED("Dual-Source Corroborated"),
  DOCUMENTED_EVIDENCE("Primary Document Corroboration")
}

data class InvestigationCase(
  val id: String,
  val title: String,
  val slug: String,
  val summary: String,
  val beat: String,
  val sensitivity: SensitivityLevel,
  val status: CaseStatus,
  val lastUpdated: Long
)

data class VaultDocument(
  val id: String,
  val caseId: String,
  val title: String,
  val fileName: String,
  val encryptedFileName: String,
  val mimeType: String,
  val fileSize: Long,
  val sha256Checksum: String,
  val classification: SensitivityLevel,
  val notes: String,
  val timestamp: Long
)

data class WhistleblowerSource(
  val id: String,
  val codeName: String,
  val organization: String,
  val clearanceLevel: SensitivityLevel,
  val contactProtocol: String,
  val pgpKeyFingerprint: String,
  val pgpPublicKey: String,
  val verificationScore: Int,
  val notes: String,
  val lastContactDate: String
)

data class EncryptedDispatch(
  val id: String,
  val senderName: String,
  val recipientName: String,
  val direction: DispatchDirection,
  val armoredCiphertext: String,
  val recipientFingerprint: String,
  val timestamp: Long,
  val isBurnAfterReading: Boolean = false,
  val isBurned: Boolean = false
)

data class FoiaRequest(
  val id: String,
  val caseId: String,
  val agencyName: String,
  val subject: String,
  val trackingNumber: String,
  val statutoryDeadlineDays: Int,
  val dateSubmitted: Long,
  val feeWaiverRequested: Boolean,
  val status: FoiaStatus,
  val statutoryBasis: String,
  val notes: String
)

data class TimelineEvent(
  val id: String,
  val caseId: String,
  val eventDate: String,
  val title: String,
  val description: String,
  val sourceAttribution: String,
  val corroborationLevel: CorroborationLevel,
  val documentHashRef: String? = null
)

data class PrePublicationAudit(
  val id: String,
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

enum class EntityNodeType(val label: String) {
  SHELL_COMPANY("Shell Company"),
  OFFICIAL("Public Official"),
  BANK_ACCOUNT("Offshore Account"),
  AGENCY("Government Body"),
  NOMINEE("Nominee Director")
}

data class NetworkEntity(
  val id: String,
  val caseId: String,
  val name: String,
  val type: EntityNodeType,
  val jurisdiction: String,
  val notes: String
)

data class EntityRelation(
  val id: String,
  val caseId: String,
  val fromId: String,
  val toId: String,
  val relationType: String,
  val transactionAmount: String? = null
)


enum class EntityNodeType(val label: String) {
  SHELL_COMPANY("Shell Company"),
  OFFICIAL("Public Official"),
  BANK_ACCOUNT("Offshore Account"),
  AGENCY("Government Body"),
  NOMINEE("Nominee Director")
}

data class NetworkEntity(
  val id: String,
  val caseId: String,
  val name: String,
  val type: EntityNodeType,
  val jurisdiction: String,
  val notes: String
)

data class EntityRelation(
  val id: String,
  val caseId: String,
  val fromId: String,
  val toId: String,
  val relationType: String,
  val transactionAmount: String? = null
)

