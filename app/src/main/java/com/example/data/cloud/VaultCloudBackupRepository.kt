package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.crypto.Base64Util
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
import com.example.data.VeritasRepository
import com.example.data.WhistleblowerSource
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import javax.crypto.SecretKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class VaultBackupSyncResult(
  val uploadedRecords: Int,
  val restoredRecords: Int,
  val skippedRecords: Int = 0
)

/**
 * Zero-Knowledge Encrypted Cloud Backup & Restore Repository.
 * Serializes investigative SQLite records & small evidence payloads, encrypts them locally
 * with AES-256-GCM using the journalist's in-memory Master Key, and syncs ciphertext blobs
 * to /users/{userId}/vault_backups/{recordId} on the named Firestore database.
 */
class VaultCloudBackupRepository(
  context: Context,
  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
    context.applicationContext.getString(R.string.firestore_database_id)
  )
) {
  private val auth = Firebase.auth

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Google Sign-In required for zero-knowledge cloud backup.")
  }

  private fun sanitizeRecordId(recordType: String, rawId: String): String {
    val safeRaw = rawId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    return "${recordType.lowercase()}_$safeRaw".take(128)
  }

  private inline fun <reified T : Enum<T>> safeEnum(name: String, default: T): T {
    return enumValues<T>().firstOrNull { it.name == name } ?: default
  }

  private suspend fun upsertEncryptedRecord(
    uid: String,
    recordType: String,
    recordId: String,
    jsonPayload: String,
    blobPlainBytes: ByteArray? = null,
    masterKey: SecretKey
  ) {
    val encryptedPayload = CryptoEngine.encryptStringToBase64(jsonPayload, masterKey)
    require(encryptedPayload.length <= 400_000) { "Encrypted payload exceeds Firestore size bound." }
    val checksum = CryptoEngine.computeSha256(jsonPayload.toByteArray(Charsets.UTF_8))

    val encryptedBlob = if (blobPlainBytes != null && blobPlainBytes.size <= 250_000) {
      val b64 = Base64Util.encode(blobPlainBytes)
      CryptoEngine.encryptStringToBase64(b64, masterKey).takeIf { it.length <= 400_000 }
    } else {
      null
    }

    val docRef = firestore.collection("users")
      .document(uid)
      .collection("vault_backups")
      .document(recordId)

    val exists = docRef.get().await().exists()
    if (exists) {
      val updateMap = mutableMapOf<String, Any>(
        "encryptedPayload" to encryptedPayload,
        "checksumSha256" to checksum,
        "schemaVersion" to 1,
        "updatedAt" to FieldValue.serverTimestamp()
      )
      if (encryptedBlob != null) {
        updateMap["encryptedBlob"] = encryptedBlob
      }
      docRef.update(updateMap).await()
    } else {
      val createMap = mutableMapOf<String, Any>(
        "userId" to uid,
        "recordType" to recordType,
        "encryptedPayload" to encryptedPayload,
        "checksumSha256" to checksum,
        "schemaVersion" to 1,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
      )
      if (encryptedBlob != null) {
        createMap["encryptedBlob"] = encryptedBlob
      }
      docRef.set(createMap).await()
    }
  }

  /**
   * Encrypts all active vault cases, documents, sources, dispatches, FOIA requests,
   * timeline events, and pre-pub audits with AES-256-GCM and syncs them to Firestore.
   */
  suspend fun syncVaultToCloud(
    repository: VeritasRepository,
    masterKey: SecretKey
  ): Result<VaultBackupSyncResult> = withContext(Dispatchers.IO) {
    var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/vault_backups"
    return@withContext try {
      val uid = requireUserId()
      var count = 0

      for (c in repository.cases.value) {
        val docId = sanitizeRecordId("CASE", c.id)
        currentPath = "users/$uid/vault_backups/$docId"
        val json = JSONObject().apply {
          put("id", c.id)
          put("title", c.title)
          put("slug", c.slug)
          put("summary", c.summary)
          put("beat", c.beat)
          put("sensitivity", c.sensitivity.name)
          put("status", c.status.name)
          put("lastUpdated", c.lastUpdated)
        }.toString()
        upsertEncryptedRecord(uid, "CASE", docId, json, null, masterKey)
        count++
      }

      for (d in repository.documents.value) {
        val docId = sanitizeRecordId("DOCUMENT", d.id)
        currentPath = "users/$uid/vault_backups/$docId"
        val blobBytes = try {
          repository.storageManager.readDecryptedData(d.encryptedFileName, masterKey)
            .takeIf { it.size <= 250_000 }
        } catch (_: Exception) {
          null
        }
        val json = JSONObject().apply {
          put("id", d.id)
          put("caseId", d.caseId)
          put("title", d.title)
          put("fileName", d.fileName)
          put("encryptedFileName", d.encryptedFileName)
          put("mimeType", d.mimeType)
          put("fileSize", d.fileSize)
          put("sha256Checksum", d.sha256Checksum)
          put("classification", d.classification.name)
          put("notes", d.notes)
          put("timestamp", d.timestamp)
        }.toString()
        upsertEncryptedRecord(uid, "DOCUMENT", docId, json, blobBytes, masterKey)
        count++
      }

      for (s in repository.sources.value) {
        val docId = sanitizeRecordId("SOURCE", s.id)
        currentPath = "users/$uid/vault_backups/$docId"
        val json = JSONObject().apply {
          put("id", s.id)
          put("codeName", s.codeName)
          put("organization", s.organization)
          put("clearanceLevel", s.clearanceLevel.name)
          put("contactProtocol", s.contactProtocol)
          put("pgpKeyFingerprint", s.pgpKeyFingerprint)
          put("pgpPublicKey", s.pgpPublicKey)
          put("verificationScore", s.verificationScore)
          put("notes", s.notes)
          put("lastContactDate", s.lastContactDate)
        }.toString()
        upsertEncryptedRecord(uid, "SOURCE", docId, json, null, masterKey)
        count++
      }

      for (disp in repository.dispatches.value) {
        val docId = sanitizeRecordId("DISPATCH", disp.id)
        currentPath = "users/$uid/vault_backups/$docId"
        val json = JSONObject().apply {
          put("id", disp.id)
          put("senderName", disp.senderName)
          put("recipientName", disp.recipientName)
          put("direction", disp.direction.name)
          put("armoredCiphertext", disp.armoredCiphertext)
          put("recipientFingerprint", disp.recipientFingerprint)
          put("timestamp", disp.timestamp)
          put("isBurnAfterReading", disp.isBurnAfterReading)
          put("isBurned", disp.isBurned)
        }.toString()
        upsertEncryptedRecord(uid, "DISPATCH", docId, json, null, masterKey)
        count++
      }

      for (f in repository.foiaRequests.value) {
        val docId = sanitizeRecordId("FOIA", f.id)
        currentPath = "users/$uid/vault_backups/$docId"
        val json = JSONObject().apply {
          put("id", f.id)
          put("caseId", f.caseId)
          put("agencyName", f.agencyName)
          put("subject", f.subject)
          put("trackingNumber", f.trackingNumber)
          put("statutoryDeadlineDays", f.statutoryDeadlineDays)
          put("dateSubmitted", f.dateSubmitted)
          put("feeWaiverRequested", f.feeWaiverRequested)
          put("status", f.status.name)
          put("statutoryBasis", f.statutoryBasis)
          put("notes", f.notes)
        }.toString()
        upsertEncryptedRecord(uid, "FOIA", docId, json, null, masterKey)
        count++
      }

      for (t in repository.timelineEvents.value) {
        val docId = sanitizeRecordId("TIMELINE", t.id)
        currentPath = "users/$uid/vault_backups/$docId"
        val json = JSONObject().apply {
          put("id", t.id)
          put("caseId", t.caseId)
          put("eventDate", t.eventDate)
          put("title", t.title)
          put("description", t.description)
          put("sourceAttribution", t.sourceAttribution)
          put("corroborationLevel", t.corroborationLevel.name)
          put("documentHashRef", t.documentHashRef ?: "")
        }.toString()
        upsertEncryptedRecord(uid, "TIMELINE", docId, json, null, masterKey)
        count++
      }

      for (a in repository.prePubAudits.value) {
        val docId = sanitizeRecordId("AUDIT", a.id)
        currentPath = "users/$uid/vault_backups/$docId"
        val json = JSONObject().apply {
          put("id", a.id)
          put("caseId", a.caseId)
          put("headline", a.headline)
          put("storyDraft", a.storyDraft)
          put("ruleOfTwoSourcesVerified", a.ruleOfTwoSourcesVerified)
          put("rightOfReplySent", a.rightOfReplySent)
          put("rightOfReplyDeadline", a.rightOfReplyDeadline)
          put("defamatoryWordingAuditPassed", a.defamatoryWordingAuditPassed)
          put("primaryDocsSecured", a.primaryDocsSecured)
          put("legalCouncilCleared", a.legalCouncilCleared)
          put("auditNotes", a.auditNotes)
        }.toString()
        upsertEncryptedRecord(uid, "AUDIT", docId, json, null, masterKey)
        count++
      }

      for (n in repository.networkEntities.value) {
        val docId = sanitizeRecordId("NETWORK_NODE", n.id)
        currentPath = "users/$uid/vault_backups/$docId"
        val json = JSONObject().apply {
          put("id", n.id)
          put("caseId", n.caseId)
          put("name", n.name)
          put("type", n.type.name)
          put("jurisdiction", n.jurisdiction)
          put("notes", n.notes)
        }.toString()
        upsertEncryptedRecord(uid, "NETWORK_NODE", docId, json, null, masterKey)
        count++
      }

      for (r in repository.entityRelations.value) {
        val docId = sanitizeRecordId("NETWORK_EDGE", r.id)
        currentPath = "users/$uid/vault_backups/$docId"
        val json = JSONObject().apply {
          put("id", r.id)
          put("caseId", r.caseId)
          put("fromId", r.fromId)
          put("toId", r.toId)
          put("relationType", r.relationType)
          put("transactionAmount", r.transactionAmount ?: "")
        }.toString()
        upsertEncryptedRecord(uid, "NETWORK_EDGE", docId, json, null, masterKey)
        count++
      }

      Result.success(VaultBackupSyncResult(uploadedRecords = count, restoredRecords = 0))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, currentPath)
      Result.failure(e)
    }
  }

  /**
   * Fetches encrypted backup records from Firestore, verifies AES-GCM authentication tags
   * using the journalist's active Master Key, and restores decrypted entries to Room SQLite.
   */
  suspend fun restoreVaultFromCloud(
    repository: VeritasRepository,
    masterKey: SecretKey
  ): Result<VaultBackupSyncResult> = withContext(Dispatchers.IO) {
    val uid = try {
      requireUserId()
    } catch (e: Exception) {
      return@withContext Result.failure(e)
    }
    val collectionPath = "users/$uid/vault_backups"

    return@withContext try {
      val snapshot = firestore.collection("users")
        .document(uid)
        .collection("vault_backups")
        .get()
        .await()

      val cases = mutableListOf<InvestigationCase>()
      val docs = mutableListOf<VaultDocument>()
      val sources = mutableListOf<WhistleblowerSource>()
      val dispatches = mutableListOf<EncryptedDispatch>()
      val foiaList = mutableListOf<FoiaRequest>()
      val timelineList = mutableListOf<TimelineEvent>()
      val audits = mutableListOf<PrePublicationAudit>()
      val networkNodes = mutableListOf<NetworkEntity>()
      val networkEdges = mutableListOf<EntityRelation>()
      var skipped = 0

      for (doc in snapshot.documents) {
        val data = doc.data ?: continue
        val recordType = data["recordType"] as? String ?: continue
        val encryptedPayload = data["encryptedPayload"] as? String ?: continue
        val encryptedBlob = data["encryptedBlob"] as? String

        val jsonStr = try {
          CryptoEngine.decryptStringFromBase64(encryptedPayload, masterKey)
        } catch (_: Exception) {
          skipped++
          continue
        }

        val obj = try {
          JSONObject(jsonStr)
        } catch (_: Exception) {
          skipped++
          continue
        }

        when (recordType) {
          "CASE" -> cases.add(
            InvestigationCase(
              id = obj.getString("id"),
              title = obj.getString("title"),
              slug = obj.getString("slug"),
              summary = obj.getString("summary"),
              beat = obj.getString("beat"),
              sensitivity = safeEnum(obj.getString("sensitivity"), SensitivityLevel.CONFIDENTIAL),
              status = safeEnum(obj.getString("status"), CaseStatus.ACTIVE_PROBE),
              lastUpdated = obj.getLong("lastUpdated")
            )
          )

          "DOCUMENT" -> {
            var encFileName = obj.getString("encryptedFileName")
            var fileSize = obj.getLong("fileSize")
            var checksum = obj.getString("sha256Checksum")
            if (!encryptedBlob.isNullOrBlank()) {
              try {
                val b64Plain = CryptoEngine.decryptStringFromBase64(encryptedBlob, masterKey)
                val rawBytes = Base64Util.decode(b64Plain)
                val stored = repository.storageManager.storeEncryptedData(rawBytes, masterKey)
                encFileName = stored.first
                fileSize = stored.second
                checksum = stored.third
              } catch (_: Exception) {
                // Keep existing metadata if blob decrypt skipped
              }
            }
            docs.add(
              VaultDocument(
                id = obj.getString("id"),
                caseId = obj.getString("caseId"),
                title = obj.getString("title"),
                fileName = obj.getString("fileName"),
                encryptedFileName = encFileName,
                mimeType = obj.getString("mimeType"),
                fileSize = fileSize,
                sha256Checksum = checksum,
                classification = safeEnum(obj.getString("classification"), SensitivityLevel.CONFIDENTIAL),
                notes = obj.getString("notes"),
                timestamp = obj.getLong("timestamp")
              )
            )
          }

          "SOURCE" -> sources.add(
            WhistleblowerSource(
              id = obj.getString("id"),
              codeName = obj.getString("codeName"),
              organization = obj.getString("organization"),
              clearanceLevel = safeEnum(obj.getString("clearanceLevel"), SensitivityLevel.CONFIDENTIAL),
              contactProtocol = obj.getString("contactProtocol"),
              pgpKeyFingerprint = obj.getString("pgpKeyFingerprint"),
              pgpPublicKey = obj.optString("pgpPublicKey", ""),
              verificationScore = obj.getInt("verificationScore"),
              notes = obj.getString("notes"),
              lastContactDate = obj.getString("lastContactDate")
            )
          )

          "DISPATCH" -> dispatches.add(
            EncryptedDispatch(
              id = obj.getString("id"),
              senderName = obj.getString("senderName"),
              recipientName = obj.getString("recipientName"),
              direction = safeEnum(obj.getString("direction"), DispatchDirection.OUTGOING),
              armoredCiphertext = obj.getString("armoredCiphertext"),
              recipientFingerprint = obj.getString("recipientFingerprint"),
              timestamp = obj.getLong("timestamp"),
              isBurnAfterReading = obj.optBoolean("isBurnAfterReading", false),
              isBurned = obj.optBoolean("isBurned", false)
            )
          )

          "FOIA" -> foiaList.add(
            FoiaRequest(
              id = obj.getString("id"),
              caseId = obj.getString("caseId"),
              agencyName = obj.getString("agencyName"),
              subject = obj.getString("subject"),
              trackingNumber = obj.getString("trackingNumber"),
              statutoryDeadlineDays = obj.getInt("statutoryDeadlineDays"),
              dateSubmitted = obj.getLong("dateSubmitted"),
              feeWaiverRequested = obj.optBoolean("feeWaiverRequested", true),
              status = safeEnum(obj.getString("status"), FoiaStatus.SUBMITTED),
              statutoryBasis = obj.getString("statutoryBasis"),
              notes = obj.getString("notes")
            )
          )

          "TIMELINE" -> timelineList.add(
            TimelineEvent(
              id = obj.getString("id"),
              caseId = obj.getString("caseId"),
              eventDate = obj.getString("eventDate"),
              title = obj.getString("title"),
              description = obj.getString("description"),
              sourceAttribution = obj.getString("sourceAttribution"),
              corroborationLevel = safeEnum(
                obj.getString("corroborationLevel"),
                CorroborationLevel.UNVERIFIED
              ),
              documentHashRef = obj.optString("documentHashRef").takeIf { it.isNotBlank() }
            )
          )

          "AUDIT" -> audits.add(
            PrePublicationAudit(
              id = obj.getString("id"),
              caseId = obj.getString("caseId"),
              headline = obj.getString("headline"),
              storyDraft = obj.getString("storyDraft"),
              ruleOfTwoSourcesVerified = obj.optBoolean("ruleOfTwoSourcesVerified", false),
              rightOfReplySent = obj.optBoolean("rightOfReplySent", false),
              rightOfReplyDeadline = obj.getString("rightOfReplyDeadline"),
              defamatoryWordingAuditPassed = obj.optBoolean("defamatoryWordingAuditPassed", false),
              primaryDocsSecured = obj.optBoolean("primaryDocsSecured", false),
              legalCouncilCleared = obj.optBoolean("legalCouncilCleared", false),
              auditNotes = obj.getString("auditNotes")
            )
          )

          "NETWORK_NODE" -> networkNodes.add(
            NetworkEntity(
              id = obj.getString("id"),
              caseId = obj.getString("caseId"),
              name = obj.getString("name"),
              type = safeEnum(obj.getString("type"), EntityNodeType.SHELL_COMPANY),
              jurisdiction = obj.getString("jurisdiction"),
              notes = obj.getString("notes")
            )
          )

          "NETWORK_EDGE" -> networkEdges.add(
            EntityRelation(
              id = obj.getString("id"),
              caseId = obj.getString("caseId"),
              fromId = obj.getString("fromId"),
              toId = obj.getString("toId"),
              relationType = obj.getString("relationType"),
              transactionAmount = obj.optString("transactionAmount").takeIf { it.isNotBlank() }
            )
          )
        }
      }

      val restoredTotal = cases.size + docs.size + sources.size + dispatches.size +
        foiaList.size + timelineList.size + audits.size + networkNodes.size + networkEdges.size

      repository.mergeRestoredVaultData(
        restoredCases = cases,
        restoredDocs = docs,
        restoredSources = sources,
        restoredDispatches = dispatches,
        restoredFoia = foiaList,
        restoredTimeline = timelineList,
        restoredAudits = audits,
        masterKey = masterKey,
        restoredEntities = networkNodes,
        restoredRelations = networkEdges
      )

      Result.success(
        VaultBackupSyncResult(
          uploadedRecords = 0,
          restoredRecords = restoredTotal,
          skippedRecords = skipped
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, collectionPath)
      Result.failure(e)
    }
  }
}
