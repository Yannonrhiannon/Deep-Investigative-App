package com.example.data

import android.content.Context
import com.example.crypto.SecureStorageManager
import com.example.crypto.VaultSecurityState
import com.example.data.sql.SqlVaultMetrics
import com.example.data.sql.VaultSqlDao
import com.example.data.sql.VaultSqlEncryptionTransformer
import com.example.data.sql.VeritasVaultDatabase
import java.util.UUID
import javax.crypto.SecretKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Unified Repository managing the encrypted investigative data layer.
 * Coordinates reactive in-memory decrypted StateFlows, encrypted SQLite Room persistence
 * (AES-256-GCM at rest), and physical encrypted file storage.
 */
class VeritasRepository(
  private val context: Context,
  val securityState: VaultSecurityState,
  val storageManager: SecureStorageManager,
  private val vaultDao: VaultSqlDao = VeritasVaultDatabase.getInstance(context).vaultSqlDao()
) {
  private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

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

  private val _networkEntities = MutableStateFlow<List<NetworkEntity>>(emptyList())
  val networkEntities: StateFlow<List<NetworkEntity>> = _networkEntities.asStateFlow()

  private val _entityRelations = MutableStateFlow<List<EntityRelation>>(emptyList())
  val entityRelations: StateFlow<List<EntityRelation>> = _entityRelations.asStateFlow()

  private val _networkEntities = MutableStateFlow<List<NetworkEntity>>(emptyList())
  val networkEntities: StateFlow<List<NetworkEntity>> = _networkEntities.asStateFlow()

  private val _entityRelations = MutableStateFlow<List<EntityRelation>>(emptyList())
  val entityRelations: StateFlow<List<EntityRelation>> = _entityRelations.asStateFlow()

  init {
    securityState.onPanicWipeTriggered = {
      storageManager.panicShredAll()
      clearInMemoryState()
      ioScope.launch {
        try {
          vaultDao.panicWipeAllTables()
        } catch (_: Exception) {}
      }
    }

    // Clear in-memory decrypted records whenever the vault locks
    ioScope.launch {
      var wasUnlocked = false
      securityState.isUnlocked.collect { unlocked ->
        if (wasUnlocked && !unlocked) {
          clearInMemoryState()
        }
        wasUnlocked = unlocked
      }
    }
  }

  private fun clearInMemoryState() {
    _cases.value = emptyList()
    _documents.value = emptyList()
    _sources.value = emptyList()
    _dispatches.value = emptyList()
    _foiaRequests.value = emptyList()
    _timelineEvents.value = emptyList()
    _prePubAudits.value = emptyList()
    _networkEntities.value = emptyList()
    _entityRelations.value = emptyList()
  }

  suspend fun getSqlMetrics(): SqlVaultMetrics = withContext(Dispatchers.IO) {
    vaultDao.getVaultMetrics()
  }

  fun loadSqlSchemaDdl(): String {
    return try {
      context.assets.open("veritas_vault_schema.sql").bufferedReader().use { it.readText() }
    } catch (_: Exception) {
      "-- Veritas Encrypted SQLite Schema (Room v1)"
    }
  }

  /**
   * Loads encrypted SQLite vault records into decrypted memory on unlock,
   * or seeds initial investigative data into SQLite if the database is empty.
   */
  fun seedInitialDataIfEmpty(masterKey: SecretKey) {
    ioScope.launch {
      val existingCases = vaultDao.getAllCases()
      if (existingCases.isNotEmpty()) {
        // Hydrate and decrypt all persisted tables from SQLite
        _cases.value = existingCases.map { VaultSqlEncryptionTransformer.toModel(it, masterKey) }
        _documents.value = vaultDao.getAllDocuments().map { VaultSqlEncryptionTransformer.toModel(it, masterKey) }
        _sources.value = vaultDao.getAllSources().map { VaultSqlEncryptionTransformer.toModel(it, masterKey) }
        _dispatches.value = vaultDao.getAllDispatches().map { VaultSqlEncryptionTransformer.toModel(it, masterKey) }
        _foiaRequests.value = vaultDao.getAllFoiaRequests().map { VaultSqlEncryptionTransformer.toModel(it, masterKey) }
        _timelineEvents.value = vaultDao.getAllTimelineEvents()
          .map { VaultSqlEncryptionTransformer.toModel(it, masterKey) }
          .sortedByDescending { it.eventDate }
        _prePubAudits.value = vaultDao.getAllPrePubAudits().map { VaultSqlEncryptionTransformer.toModel(it, masterKey) }
        val existingEntities = vaultDao.getAllNetworkEntities()
        if (existingEntities.isNotEmpty()) {
          _networkEntities.value = existingEntities.map { VaultSqlEncryptionTransformer.toModel(it, masterKey) }
          _entityRelations.value = vaultDao.getAllEntityRelations().map { VaultSqlEncryptionTransformer.toModel(it, masterKey) }
        } else {
          seedDefaultNetworkGraph("case-offshore", masterKey)
        }
        return@launch
      }

      if (_cases.value.isNotEmpty()) return@launch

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
      vaultDao.upsertCases(initialCases.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })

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
      vaultDao.upsertSources(initialSources.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })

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
      vaultDao.upsertDocuments(initialDocs.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })

      // Seed Timeline Events
      val initialTimeline = listOf(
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
      ).sortedByDescending { it.eventDate }
      _timelineEvents.value = initialTimeline
      vaultDao.upsertTimelineEvents(initialTimeline.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })

      // Seed FOIA Requests
      val initialFoia = listOf(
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
      _foiaRequests.value = initialFoia
      vaultDao.upsertFoiaRequests(initialFoia.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })

      // Seed Pre-Publication Scrub Audit
      val initialAudits = listOf(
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
      _prePubAudits.value = initialAudits
      vaultDao.upsertPrePubAudits(initialAudits.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })

      seedDefaultNetworkGraph(case1Id, masterKey)
    }
  }

  private suspend fun seedDefaultNetworkGraph(caseId: String, masterKey: SecretKey) {
    val defaultEntities = listOf(
      NetworkEntity("e1", caseId, "Blue Harbor Investments Ltd", EntityNodeType.SHELL_COMPANY, "British Virgin Islands", "Registered nominee company BVI #984210"),
      NetworkEntity("e2", caseId, "Mayor Marcus Vance", EntityNodeType.OFFICIAL, "Harbor City", "Approved $48M port dredging tender without commission vote"),
      NetworkEntity("e3", caseId, "Canton Trust Escrow Acct", EntityNodeType.BANK_ACCOUNT, "Zurich / Switzerland", "Routing account receiving $2.45M 48h before tender award"),
      NetworkEntity("e4", caseId, "Elena Rostova (Nominee)", EntityNodeType.NOMINEE, "Cyprus", "Acts as sole director for 14 registered shell corporations"),
      NetworkEntity("e5", caseId, "Harbor City Port Authority", EntityNodeType.AGENCY, "Municipal Government", "Tender issuing public commission")
    )
    val defaultRelations = listOf(
      EntityRelation("rel-1", caseId, "e2", "e5", "Presides Over Commission"),
      EntityRelation("rel-2", caseId, "e5", "e1", "Awarded Dredging Tender", "$48,000,000"),
      EntityRelation("rel-3", caseId, "e1", "e3", "Wire Transfer Execution", "$2,450,000"),
      EntityRelation("rel-4", caseId, "e4", "e1", "Nominee Director Representation"),
      EntityRelation("rel-5", caseId, "e3", "e2", "Beneficial Kickback Flow", "$2,450,000")
    )
    _networkEntities.value = defaultEntities
    _entityRelations.value = defaultRelations
    vaultDao.upsertNetworkEntities(defaultEntities.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })
    vaultDao.upsertEntityRelations(defaultRelations.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })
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
    securityState.getActiveMasterKey()?.let { key ->
      ioScope.launch { vaultDao.upsertCase(VaultSqlEncryptionTransformer.toEntity(newCase, key)) }
    }
    return newCase
  }

  fun updateCaseStatus(caseId: String, status: CaseStatus) {
    val now = System.currentTimeMillis()
    _cases.update { list ->
      list.map { if (it.id == caseId) it.copy(status = status, lastUpdated = now) else it }
    }
    ioScope.launch {
      vaultDao.updateCaseStatus(caseId, status.name, now)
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
    return addPreEncryptedDocument(
      caseId = caseId,
      title = title,
      fileName = fileName,
      encryptedFileName = encFile,
      mimeType = if (fileName.endsWith(".csv")) "text/csv" else "text/plain",
      fileSize = size,
      sha256Checksum = checksum,
      classification = classification,
      notes = notes,
      masterKey = masterKey
    )
  }

  fun addPreEncryptedDocument(
    caseId: String,
    title: String,
    fileName: String,
    encryptedFileName: String,
    mimeType: String,
    fileSize: Long,
    sha256Checksum: String,
    classification: SensitivityLevel,
    notes: String,
    masterKey: SecretKey
  ): VaultDocument {
    val doc = VaultDocument(
      id = "doc-${UUID.randomUUID().toString().take(8)}",
      caseId = caseId,
      title = title,
      fileName = fileName,
      encryptedFileName = encryptedFileName,
      mimeType = mimeType,
      fileSize = fileSize,
      sha256Checksum = sha256Checksum,
      classification = classification,
      notes = notes,
      timestamp = System.currentTimeMillis()
    )
    _documents.update { listOf(doc) + it }
    ioScope.launch {
      vaultDao.upsertDocument(VaultSqlEncryptionTransformer.toEntity(doc, masterKey))
    }
    return doc
  }

  fun shredDocument(documentId: String) {
    val doc = _documents.value.find { it.id == documentId }
    if (doc != null) {
      storageManager.shredFile(doc.encryptedFileName)
      _documents.update { list -> list.filterNot { it.id == documentId } }
      ioScope.launch { vaultDao.deleteDocumentById(documentId) }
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
    securityState.getActiveMasterKey()?.let { key ->
      ioScope.launch { vaultDao.upsertSource(VaultSqlEncryptionTransformer.toEntity(src, key)) }
    }
    return src
  }

  /**
   * Emergency Burn Protocol for a specific source: Purges all logs, records, and contact notes
   * regarding this specific whistleblower immediately from memory and SQLite.
   */
  fun burnSource(sourceId: String) {
    _sources.update { list -> list.filterNot { it.id == sourceId } }
    ioScope.launch { vaultDao.deleteSourceById(sourceId) }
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
    securityState.getActiveMasterKey()?.let { key ->
      ioScope.launch { vaultDao.upsertDispatch(VaultSqlEncryptionTransformer.toEntity(dispatch, key)) }
    }
    return dispatch
  }

  fun burnDispatch(dispatchId: String) {
    val marker = "[PERMANENTLY SHREDDED - DEAD DROP PURGED]"
    _dispatches.update { list ->
      list.map { if (it.id == dispatchId) it.copy(isBurned = true, armoredCiphertext = marker) else it }
    }
    ioScope.launch { vaultDao.markDispatchBurned(dispatchId, marker) }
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
    securityState.getActiveMasterKey()?.let { key ->
      ioScope.launch { vaultDao.upsertTimelineEvent(VaultSqlEncryptionTransformer.toEntity(event, key)) }
    }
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
    securityState.getActiveMasterKey()?.let { key ->
      ioScope.launch { vaultDao.upsertFoiaRequest(VaultSqlEncryptionTransformer.toEntity(req, key)) }
    }
    return req
  }

  fun updateFoiaStatus(foiaId: String, status: FoiaStatus) {
    _foiaRequests.update { list ->
      list.map { if (it.id == foiaId) it.copy(status = status) else it }
    }
    ioScope.launch { vaultDao.updateFoiaStatus(foiaId, status.name) }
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
    securityState.getActiveMasterKey()?.let { key ->
      ioScope.launch { vaultDao.upsertPrePubAudit(VaultSqlEncryptionTransformer.toEntity(audit, key)) }
    }
  }

  // --- ENTITY & SHELL NETWORK GRAPH ---
  fun addNetworkEntity(
    caseId: String,
    name: String,
    type: EntityNodeType,
    jurisdiction: String,
    notes: String
  ): NetworkEntity {
    val entity = NetworkEntity(
      id = "ent-${UUID.randomUUID().toString().take(8)}",
      caseId = caseId,
      name = name,
      type = type,
      jurisdiction = jurisdiction,
      notes = notes
    )
    _networkEntities.update { it + entity }
    securityState.getActiveMasterKey()?.let { key ->
      ioScope.launch { vaultDao.upsertNetworkEntity(VaultSqlEncryptionTransformer.toEntity(entity, key)) }
    }
    return entity
  }

  fun addEntityRelation(
    caseId: String,
    fromId: String,
    toId: String,
    relationType: String,
    transactionAmount: String? = null
  ): EntityRelation {
    val relation = EntityRelation(
      id = "rel-${UUID.randomUUID().toString().take(8)}",
      caseId = caseId,
      fromId = fromId,
      toId = toId,
      relationType = relationType,
      transactionAmount = transactionAmount?.takeIf { it.isNotBlank() }
    )
    _entityRelations.update { it + relation }
    securityState.getActiveMasterKey()?.let { key ->
      ioScope.launch { vaultDao.upsertEntityRelation(VaultSqlEncryptionTransformer.toEntity(relation, key)) }
    }
    return relation
  }

  // --- CLOUD RESTORE MERGE ---
  suspend fun mergeRestoredVaultData(
    restoredCases: List<InvestigationCase>,
    restoredDocs: List<VaultDocument>,
    restoredSources: List<WhistleblowerSource>,
    restoredDispatches: List<EncryptedDispatch>,
    restoredFoia: List<FoiaRequest>,
    restoredTimeline: List<TimelineEvent>,
    restoredAudits: List<PrePublicationAudit>,
    masterKey: SecretKey,
    restoredEntities: List<NetworkEntity> = emptyList(),
    restoredRelations: List<EntityRelation> = emptyList()
  ) = withContext(Dispatchers.IO) {
    if (restoredCases.isNotEmpty()) {
      vaultDao.upsertCases(restoredCases.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })
      _cases.update { current ->
        val map = current.associateBy { it.id }.toMutableMap()
        restoredCases.forEach { map[it.id] = it }
        map.values.sortedByDescending { it.lastUpdated }
      }
    }
    if (restoredDocs.isNotEmpty()) {
      vaultDao.upsertDocuments(restoredDocs.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })
      _documents.update { current ->
        val map = current.associateBy { it.id }.toMutableMap()
        restoredDocs.forEach { map[it.id] = it }
        map.values.sortedByDescending { it.timestamp }
      }
    }
    if (restoredSources.isNotEmpty()) {
      vaultDao.upsertSources(restoredSources.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })
      _sources.update { current ->
        val map = current.associateBy { it.id }.toMutableMap()
        restoredSources.forEach { map[it.id] = it }
        map.values.toList()
      }
    }
    if (restoredDispatches.isNotEmpty()) {
      restoredDispatches.forEach {
        vaultDao.upsertDispatch(VaultSqlEncryptionTransformer.toEntity(it, masterKey))
      }
      _dispatches.update { current ->
        val map = current.associateBy { it.id }.toMutableMap()
        restoredDispatches.forEach { map[it.id] = it }
        map.values.sortedByDescending { it.timestamp }
      }
    }
    if (restoredFoia.isNotEmpty()) {
      vaultDao.upsertFoiaRequests(restoredFoia.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })
      _foiaRequests.update { current ->
        val map = current.associateBy { it.id }.toMutableMap()
        restoredFoia.forEach { map[it.id] = it }
        map.values.sortedByDescending { it.dateSubmitted }
      }
    }
    if (restoredTimeline.isNotEmpty()) {
      vaultDao.upsertTimelineEvents(restoredTimeline.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })
      _timelineEvents.update { current ->
        val map = current.associateBy { it.id }.toMutableMap()
        restoredTimeline.forEach { map[it.id] = it }
        map.values.sortedByDescending { it.eventDate }
      }
    }
    if (restoredAudits.isNotEmpty()) {
      vaultDao.upsertPrePubAudits(restoredAudits.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })
      _prePubAudits.update { current ->
        val map = current.associateBy { it.id }.toMutableMap()
        restoredAudits.forEach { map[it.id] = it }
        map.values.toList()
      }
    }
    if (restoredEntities.isNotEmpty()) {
      vaultDao.upsertNetworkEntities(restoredEntities.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })
      _networkEntities.update { current ->
        val map = current.associateBy { it.id }.toMutableMap()
        restoredEntities.forEach { map[it.id] = it }
        map.values.toList()
      }
    }
    if (restoredRelations.isNotEmpty()) {
      vaultDao.upsertEntityRelations(restoredRelations.map { VaultSqlEncryptionTransformer.toEntity(it, masterKey) })
      _entityRelations.update { current ->
        val map = current.associateBy { it.id }.toMutableMap()
        restoredRelations.forEach { map[it.id] = it }
        map.values.toList()
      }
    }
  }
}
