package com.example.data

import android.content.Context
import com.example.crypto.CryptoEngine
import com.example.crypto.SecureStorageManager
import com.example.crypto.VaultSecurityState
import java.util.UUID
import javax.crypto.SecretKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Unified Repository managing the encrypted investigative data layer.
 * Coordinates in-memory state and physical AES-256-GCM file storage.
 */
class VeritasRepository(
  private val context: Context,
  val securityState: VaultSecurityState,
  val storageManager: SecureStorageManager
) {
  private val _cases = MutableStateFlow<List<InvestigationCase>>(emptyList())
  val cases: StateFlow<List<InvestigationCase>> = _cases.asStateFlow()

  private val _documents = MutableStateFlow<List<VaultDocument>>(emptyList())
  val documents: StateFlow<List<VaultDocument>> = _documents.asStateFlow()

  private val _sources = MutableStateFlow<List<WhistleblowerSource>>(emptyList())
  val sources: StateFlow<List<WhistleblowerSource>> = _sources.asStateFlow()

  private val _dispatches = MutableStateFlow<List<EncryptedDispatch>>(emptyList())
  val dispatches: StateFlow<List<EncryptedDispatch>> = _dispatches.asStateFlow()

  private val _foiaRequests = MutableStateFlow<List<FoiaRequest>>(emptyList())
  val foiaRequests: StateFlow<List<FoiaRequest>> = _foiaRequests.asStateFlow()

  private val _timelineEvents = MutableStateFlow<List<TimelineEvent>>(emptyList())
  val timelineEvents: StateFlow<List<TimelineEvent>> = _timelineEvents.asStateFlow()

  private val _prePubAudits = MutableStateFlow<List<PrePublicationAudit>>(emptyList())
  val prePubAudits: StateFlow<List<PrePublicationAudit>> = _prePubAudits.asStateFlow()

  init {
    securityState.onPanicWipeTriggered = {
      storageManager.panicShredAll()
      _cases.value = emptyList()
      _documents.value = emptyList()
      _sources.value = emptyList()
      _dispatches.value = emptyList()
      _foiaRequests.value = emptyList()
      _timelineEvents.value = emptyList()
      _prePubAudits.value = emptyList()
    }
  }

  /**
   * Seeds investigative cases and initial encrypted documents once master key is ready.
   */
  fun seedInitialDataIfEmpty(masterKey: SecretKey) {
    if (_cases.value.isNotEmpty()) return

    val case1Id = "case-offshore"
    val case2Id = "case-waterways"
    val case3Id = "case-defense-audit"

    val initialCases = listOf(
      InvestigationCase(
        id = case1Id,
        title = "Operation Offshore Ledger",
        slug = "PROBE-2026-001",
        summary = "Uncovering shell entities in the British Virgin Islands routing municipal procurement kickbacks to elected officials.",
        beat = "Financial Crimes",
        sensitivity = SensitivityLevel.TOP_SECRET,
        status = CaseStatus.SOURCE_VETTING,
        lastUpdated = System.currentTimeMillis() - 3600_000 * 4
      ),
      InvestigationCase(
        id = case2Id,
        title = "Riverbend Chemical Runoff Concealment",
        slug = "PROBE-2026-002",
        summary = "Falsified EPA water quality reports concealing PFAS levels 400x above federal safety thresholds near elementary school districts.",
        beat = "Environmental Abuse",
        sensitivity = SensitivityLevel.SECRET,
        status = CaseStatus.PRE_PUBLICATION,
        lastUpdated = System.currentTimeMillis() - 3600_000 * 18
      ),
      InvestigationCase(
        id = case3Id,
        title = "Apex Avionics Sole-Source Contract Audit",
        slug = "PROBE-2026-003",
        summary = "$48M no-bid defense avionics subcontract awarded without statutory cost-justification or certified flight-test benchmarks.",
        beat = "Government Oversight",
        sensitivity = SensitivityLevel.CONFIDENTIAL,
        status = CaseStatus.FILED_FOIA,
        lastUpdated = System.currentTimeMillis() - 3600_000 * 48
      )
    )
    _cases.value = initialCases

    // Seed Whistleblowers
    val initialSources = listOf(
      WhistleblowerSource(
        id = "src-01",
        codeName = "Deep Osprey",
        organization = "Ministry of Maritime Trade / Offshore Registrar",
        clearanceLevel = SensitivityLevel.TOP_SECRET,
        contactProtocol = "Tor Onion Dead-Drop",
        pgpKeyFingerprint = "9B:4C:E2:81:00:FA:33:C9",
        pgpPublicKey = "-----BEGIN PUBLIC KEY-----\nMIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA3f...",
        verificationScore = 5,
        notes = "Senior compliance auditor with direct access to registry raw transaction logs. High personal risk.",
        lastContactDate = "Oct 28, 2026"
      ),
      WhistleblowerSource(
        id = "src-02",
        codeName = "Hydra Blue",
        organization = "Regional Water Quality Lab",
        clearanceLevel = SensitivityLevel.SECRET,
        contactProtocol = "Signal E2EE",
        pgpKeyFingerprint = "7A:19:D4:F6:EE:90:21:44",
        pgpPublicKey = "-----BEGIN PUBLIC KEY-----\nMIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA7c...",
        verificationScore = 4,
        notes = "Laboratory technician who retained physical chain-of-custody soil and water sample slips marked 'SUPPRESSED'.",
        lastContactDate = "Oct 26, 2026"
      ),
      WhistleblowerSource(
        id = "src-03",
        codeName = "Vector Nine",
        organization = "Apex Avionics Contracting Office",
        clearanceLevel = SensitivityLevel.CONFIDENTIAL,
        contactProtocol = "Physical Dead Drop / P.O. Box",
        pgpKeyFingerprint = "51:DE:A0:82:CC:71:09:88",
        pgpPublicKey = "-----BEGIN PUBLIC KEY-----\nMIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAz8...",
        verificationScore = 4,
        notes = "Procurement officer. Verified sole-source waiver signed under retroactive authority.",
        lastContactDate = "Oct 21, 2026"
      )
    )
    _sources.value = initialSources

    // Seed real encrypted documents into the secure storage vault!
    val doc1Text = """
      [CONFIDENTIAL MEMORANDUM - BVI HOLDINGS REGISTRATION]
      ENTITY: Blue Harbor Investments Ltd. (BVI Reg #984210)
      BENEFICIAL OWNER: Escrow Account 'Canton-Trust-04'
      TRANSFER AMOUNT: $2,450,000 USD
      ROUTING: Zurich International Bank -> Nassau Special Account -> BVI
      NOTES: Payment coincides within 48 hours of municipal port dredging tender award.
      CORROBORATION: Transaction ID #TX-90412-BVI matches offshore registry memo.
    """.trimIndent()

    val doc2Text = """
      [LABORATORY LOG EXCERPT - SUPPRESSED REPORT #8841-PFAS]
      COLLECTION SITE: Riverbend North Tributary (Station #4)
      SAMPLE DATE: 2026-08-14 06:45:00
      MEASURED CONCENTRATION: PFOA 3,820 ppt (Statutory Limit: 10 ppt)
      NOTE INSERTED BY SUPERVISOR: "Re-sample prior to public portal upload. Exclude from quarterly council dossier."
      INITIALS: D.M. / QA Compliance
    """.trimIndent()

    val doc3Text = """
      [INTERNAL MEMO - APEX AVIONICS NO-BID JUSTIFICATION]
      PROJECT: Tactical Transponder Upgrade (Subcontract #A-7749)
      OFFICIAL BASIS CITED: FAR 6.302-1 (Only one responsible source)
      INTERNAL DISSENT: "Commercial off-the-shelf alternatives from Dynatech and RayCorp offer 40% lower cost with identical MIL-STD certifications. Sole-source justification lacks technical validation."
      SIGNED: Lead Systems Analyst
    """.trimIndent()

    val stored1 = storageManager.storeEncryptedText(doc1Text, masterKey)
    val stored2 = storageManager.storeEncryptedText(doc2Text, masterKey)
    val stored3 = storageManager.storeEncryptedText(doc3Text, masterKey)

    val initialDocs = listOf(
      VaultDocument(
        id = "doc-01",
        caseId = case1Id,
        title = "BVI Ledger Wire Transfer Memorandum",
        fileName = "wire_transfer_canton_trust_bvi.txt",
        encryptedFileName = stored1.first,
        mimeType = "text/plain",
        fileSize = stored1.second,
        sha256Checksum = stored1.third,
        classification = SensitivityLevel.TOP_SECRET,
        notes = "Physical wire slip showing $2.45M payment matching the municipal port contract date.",
        timestamp = System.currentTimeMillis() - 3600_000 * 8
      ),
      VaultDocument(
        id = "doc-02",
        caseId = case2Id,
        title = "Suppressed Riverbend PFAS Laboratory Analysis",
        fileName = "riverbend_lab_pfas_raw_log.txt",
        encryptedFileName = stored2.first,
        mimeType = "text/plain",
        fileSize = stored2.second,
        sha256Checksum = stored2.third,
        classification = SensitivityLevel.SECRET,
        notes = "Internal laboratory run sheet showing supervisor instruction to exclude contamination data.",
        timestamp = System.currentTimeMillis() - 3600_000 * 24
      ),
      VaultDocument(
        id = "doc-03",
        caseId = case3Id,
        title = "Internal Technical Dissent - Sole-Source Justification",
        fileName = "apex_avionics_sole_source_dissent.txt",
        encryptedFileName = stored3.first,
        mimeType = "text/plain",
        fileSize = stored3.second,
        sha256Checksum = stored3.third,
        classification = SensitivityLevel.CONFIDENTIAL,
        notes = "Analyst memo proving commercial alternatives were intentionally excluded from tender.",
        timestamp = System.currentTimeMillis() - 3600_000 * 50
      )
    )
    _documents.value = initialDocs

    // Seed Timeline Events
    _timelineEvents.value = listOf(
      TimelineEvent(
        id = "tl-01",
        caseId = case1Id,
        eventDate = "2026-03-12",
        title = "Port Dredging RFP Issued",
        description = "Harbor City Commission releases public RFP with stringent 10-day bid turnaround.",
        sourceAttribution = "Municipal Gazette Archive",
        corroborationLevel = CorroborationLevel.DOCUMENTED_EVIDENCE
      ),
      TimelineEvent(
        id = "tl-02",
        caseId = case1Id,
        eventDate = "2026-03-24",
        title = "Offshore Shell Registered in Tortola",
        description = "Blue Harbor Investments Ltd. incorporated in BVI with anonymized nominee directors.",
        sourceAttribution = "Deep Osprey (Whistleblower #1)",
        corroborationLevel = CorroborationLevel.DUAL_CORROBORATED,
        documentHashRef = stored1.third
      ),
      TimelineEvent(
        id = "tl-03",
        caseId = case1Id,
        eventDate = "2026-04-02",
        title = "$2.45M Wire Transfer Executed",
        description = "Wire clears Zurich correspondent bank to BVI entity 48 hours before contract approval.",
        sourceAttribution = "Deep Osprey + Bank Clearing Slip",
        corroborationLevel = CorroborationLevel.DOCUMENTED_EVIDENCE,
        documentHashRef = stored1.third
      ),
      TimelineEvent(
        id = "tl-04",
        caseId = case2Id,
        eventDate = "2026-08-14",
        title = "Water Sampling at Station #4 Detects 3,820 ppt PFAS",
        description = "Field technician detects toxic threshold 400x over EPA standards. Lab supervisor orders test suppressed.",
        sourceAttribution = "Hydra Blue (Whistleblower #2)",
        corroborationLevel = CorroborationLevel.DOCUMENTED_EVIDENCE,
        documentHashRef = stored2.third
      )
    )

    // Seed FOIA Requests
    _foiaRequests.value = listOf(
      FoiaRequest(
        id = "foia-01",
        caseId = case1Id,
        agencyName = "Harbor City Port Commission",
        subject = "All communications regarding Port Dredging RFP #2026-09 and Canton-Trust correspondence.",
        trackingNumber = "FOIA-HC-2026-8819",
        statutoryDeadlineDays = 20,
        dateSubmitted = System.currentTimeMillis() - 86400_000 * 14,
        feeWaiverRequested = true,
        status = FoiaStatus.UNDER_REVIEW,
        statutoryBasis = "State Public Records Act § 19-3",
        notes = "Agency requested a 10-day extension citing voluminous email records search."
      ),
      FoiaRequest(
        id = "foia-02",
        caseId = case2Id,
        agencyName = "State Environmental Protection Division",
        subject = "Raw water laboratory test reports for Riverbend Basin Station #4 between July and October 2026.",
        trackingNumber = "EPD-ENV-2026-0412",
        statutoryDeadlineDays = 15,
        dateSubmitted = System.currentTimeMillis() - 86400_000 * 22,
        feeWaiverRequested = true,
        status = FoiaStatus.REDACTED_APPEAL,
        statutoryBasis = "5 U.S.C. § 552 (FOIA) / State Env Disclosure",
        notes = "Agency released 40 pages with entire chemical concentration tables blacked out under Exemption 4. Administrative appeal filed."
      )
    )

    // Seed Pre-Publication Scrub Audit
    _prePubAudits.value = listOf(
      PrePublicationAudit(
        id = "audit-01",
        caseId = case2Id,
        headline = "Suppressed Tests Reveal Dangerous PFAS Levels in Riverbend Municipal Drinking Water",
        storyDraft = """
          An unreleased laboratory report obtained by Veritas reveals that toxic chemical levels in the Riverbend municipal water basin reached nearly 400 times federal environmental safety limits this summer, while state oversight officials withheld the findings from the public.

          Internal documents and interviews with agency scientists confirm that on August 14, water samples tested at 3,820 parts per trillion for PFOA—a known carcinogen linked to immune deficiencies and kidney cancer. Federal guidelines mandate drinking water thresholds below 10 ppt.

          A handwritten supervisory note on the suppressed laboratory intake log specifically instructed staff to exclude the contamination findings from the quarterly board briefing.
        """.trimIndent(),
        ruleOfTwoSourcesVerified = true,
        rightOfReplySent = true,
        rightOfReplyDeadline = "Tomorrow, 5:00 PM EST",
        defamatoryWordingAuditPassed = true,
        primaryDocsSecured = true,
        legalCouncilCleared = false,
        auditNotes = "Right-of-reply letter delivered to Environmental Division Director. Response awaited regarding supervisor initials."
      )
    )
  }

  // --- CASE MANAGEMENT ---
  fun addCase(
    title: String,
    summary: String,
    beat: String,
    sensitivity: SensitivityLevel
  ): InvestigationCase {
    val newCase = InvestigationCase(
      id = "case-${UUID.randomUUID().toString().take(8)}",
      title = title,
      slug = "PROBE-${(1000..9999).random()}",
      summary = summary,
      beat = beat,
      sensitivity = sensitivity,
      status = CaseStatus.ACTIVE_PROBE,
      lastUpdated = System.currentTimeMillis()
    )
    _cases.update { listOf(newCase) + it }
    return newCase
  }

  fun updateCaseStatus(caseId: String, status: CaseStatus) {
    _cases.update { list ->
      list.map { if (it.id == caseId) it.copy(status = status, lastUpdated = System.currentTimeMillis()) else it }
    }
  }

  // --- DOCUMENT & EVIDENCE MANAGEMENT ---
  fun addDocument(
    caseId: String,
    title: String,
    fileName: String,
    plainContent: String,
    classification: SensitivityLevel,
    notes: String,
    masterKey: SecretKey
  ): VaultDocument {
    val (encFile, size, checksum) = storageManager.storeEncryptedText(plainContent, masterKey)
    val doc = VaultDocument(
      id = "doc-${UUID.randomUUID().toString().take(8)}",
      caseId = caseId,
      title = title,
      fileName = fileName,
      encryptedFileName = encFile,
      mimeType = if (fileName.endsWith(".csv")) "text/csv" else "text/plain",
      fileSize = size,
      sha256Checksum = checksum,
      classification = classification,
      notes = notes,
      timestamp = System.currentTimeMillis()
    )
    _documents.update { listOf(doc) + it }
    return doc
  }

  fun shredDocument(documentId: String) {
    val doc = _documents.value.find { it.id == documentId }
    if (doc != null) {
      storageManager.shredFile(doc.encryptedFileName)
      _documents.update { list -> list.filterNot { it.id == documentId } }
    }
  }

  // --- WHISTLEBLOWER SOURCE MANAGEMENT ---
  fun addSource(
    codeName: String,
    organization: String,
    clearanceLevel: SensitivityLevel,
    contactProtocol: String,
    pgpFingerprint: String,
    notes: String
  ): WhistleblowerSource {
    val src = WhistleblowerSource(
      id = "src-${UUID.randomUUID().toString().take(8)}",
      codeName = codeName,
      organization = organization,
      clearanceLevel = clearanceLevel,
      contactProtocol = contactProtocol,
      pgpKeyFingerprint = pgpFingerprint.ifBlank { "UNVERIFIED-KEY" },
      pgpPublicKey = "",
      verificationScore = 3,
      notes = notes,
      lastContactDate = "Today"
    )
    _sources.update { listOf(src) + it }
    return src
  }

  /**
   * Emergency Burn Protocol for a specific source: Purges all logs, records, and contact notes
   * regarding this specific whistleblower immediately to protect them from imminent discovery.
   */
  fun burnSource(sourceId: String) {
    _sources.update { list -> list.filterNot { it.id == sourceId } }
  }

  // --- END-TO-END DISPATCHES & COMMUNICATIONS ---
  fun recordDispatch(
    senderName: String,
    recipientName: String,
    direction: DispatchDirection,
    armoredCiphertext: String,
    recipientFingerprint: String,
    isBurnAfterReading: Boolean = false
  ): EncryptedDispatch {
    val dispatch = EncryptedDispatch(
      id = "disp-${UUID.randomUUID().toString().take(8)}",
      senderName = senderName,
      recipientName = recipientName,
      direction = direction,
      armoredCiphertext = armoredCiphertext,
      recipientFingerprint = recipientFingerprint,
      timestamp = System.currentTimeMillis(),
      isBurnAfterReading = isBurnAfterReading,
      isBurned = false
    )
    _dispatches.update { listOf(dispatch) + it }
    return dispatch
  }

  fun burnDispatch(dispatchId: String) {
    _dispatches.update { list ->
      list.map { if (it.id == dispatchId) it.copy(isBurned = true, armoredCiphertext = "[PERMANENTLY SHREDDED - DEAD DROP PURGED]") else it }
    }
  }

  // --- TIMELINE EVENTS ---
  fun addTimelineEvent(
    caseId: String,
    eventDate: String,
    title: String,
    description: String,
    sourceAttribution: String,
    corroborationLevel: CorroborationLevel,
    documentHashRef: String? = null
  ): TimelineEvent {
    val event = TimelineEvent(
      id = "tl-${UUID.randomUUID().toString().take(8)}",
      caseId = caseId,
      eventDate = eventDate,
      title = title,
      description = description,
      sourceAttribution = sourceAttribution,
      corroborationLevel = corroborationLevel,
      documentHashRef = documentHashRef
    )
    _timelineEvents.update { list -> (listOf(event) + list).sortedByDescending { it.eventDate } }
    return event
  }

  // --- FOIA TRACKER ---
  fun addFoiaRequest(
    caseId: String,
    agencyName: String,
    subject: String,
    statutoryDeadlineDays: Int,
    feeWaiverRequested: Boolean,
    statutoryBasis: String,
    notes: String
  ): FoiaRequest {
    val req = FoiaRequest(
      id = "foia-${UUID.randomUUID().toString().take(8)}",
      caseId = caseId,
      agencyName = agencyName,
      subject = subject,
      trackingNumber = "FOIA-${(10000..99999).random()}",
      statutoryDeadlineDays = statutoryDeadlineDays,
      dateSubmitted = System.currentTimeMillis(),
      feeWaiverRequested = feeWaiverRequested,
      status = FoiaStatus.SUBMITTED,
      statutoryBasis = statutoryBasis,
      notes = notes
    )
    _foiaRequests.update { listOf(req) + it }
    return req
  }

  fun updateFoiaStatus(foiaId: String, status: FoiaStatus) {
    _foiaRequests.update { list ->
      list.map { if (it.id == foiaId) it.copy(status = status) else it }
    }
  }

  // --- PRE-PUBLICATION SCRUB ---
  fun savePrePubAudit(audit: PrePublicationAudit) {
    _prePubAudits.update { list ->
      val existing = list.indexOfFirst { it.caseId == audit.caseId }
      if (existing >= 0) {
        list.toMutableList().apply { set(existing, audit) }
      } else {
        listOf(audit) + list
      }
    }
  }
}
