package com.example.data.sql

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class SqlVaultMetrics(
  val casesCount: Int,
  val documentsCount: Int,
  val sourcesCount: Int,
  val dispatchesCount: Int,
  val foiaCount: Int,
  val timelineCount: Int,
  val auditsCount: Int,
  val entitiesCount: Int = 0,
  val relationsCount: Int = 0
) {
  val totalRows: Int
    get() = casesCount + documentsCount + sourcesCount + dispatchesCount + foiaCount +
      timelineCount + auditsCount + entitiesCount + relationsCount
}

@Dao
interface VaultSqlDao {
  // --- Investigation Cases ---
  @Query("SELECT * FROM investigation_cases ORDER BY lastUpdated DESC")
  fun observeCases(): Flow<List<InvestigationCaseEntity>>

  @Query("SELECT * FROM investigation_cases ORDER BY lastUpdated DESC")
  suspend fun getAllCases(): List<InvestigationCaseEntity>

  @Query("SELECT COUNT(*) FROM investigation_cases")
  suspend fun countCases(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCase(entity: InvestigationCaseEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCases(entities: List<InvestigationCaseEntity>)

  @Query("UPDATE investigation_cases SET status = :status, lastUpdated = :updatedAt WHERE id = :caseId")
  suspend fun updateCaseStatus(caseId: String, status: String, updatedAt: Long)

  // --- Vault Documents ---
  @Query("SELECT * FROM vault_documents ORDER BY timestamp DESC")
  fun observeDocuments(): Flow<List<VaultDocumentEntity>>

  @Query("SELECT * FROM vault_documents ORDER BY timestamp DESC")
  suspend fun getAllDocuments(): List<VaultDocumentEntity>

  @Query("SELECT COUNT(*) FROM vault_documents")
  suspend fun countDocuments(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDocument(entity: VaultDocumentEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDocuments(entities: List<VaultDocumentEntity>)

  @Query("DELETE FROM vault_documents WHERE id = :documentId")
  suspend fun deleteDocumentById(documentId: String)

  // --- Whistleblower Sources ---
  @Query("SELECT * FROM whistleblower_sources")
  fun observeSources(): Flow<List<WhistleblowerSourceEntity>>

  @Query("SELECT * FROM whistleblower_sources")
  suspend fun getAllSources(): List<WhistleblowerSourceEntity>

  @Query("SELECT COUNT(*) FROM whistleblower_sources")
  suspend fun countSources(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSource(entity: WhistleblowerSourceEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSources(entities: List<WhistleblowerSourceEntity>)

  @Query("DELETE FROM whistleblower_sources WHERE id = :sourceId")
  suspend fun deleteSourceById(sourceId: String)

  // --- Encrypted Dispatches ---
  @Query("SELECT * FROM encrypted_dispatches ORDER BY timestamp DESC")
  fun observeDispatches(): Flow<List<EncryptedDispatchEntity>>

  @Query("SELECT * FROM encrypted_dispatches ORDER BY timestamp DESC")
  suspend fun getAllDispatches(): List<EncryptedDispatchEntity>

  @Query("SELECT COUNT(*) FROM encrypted_dispatches")
  suspend fun countDispatches(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDispatch(entity: EncryptedDispatchEntity)

  @Query("UPDATE encrypted_dispatches SET isBurned = 1, armoredCiphertext = :burnedMarker WHERE id = :dispatchId")
  suspend fun markDispatchBurned(dispatchId: String, burnedMarker: String)

  // --- FOIA Requests ---
  @Query("SELECT * FROM foia_requests ORDER BY dateSubmitted DESC")
  fun observeFoiaRequests(): Flow<List<FoiaRequestEntity>>

  @Query("SELECT * FROM foia_requests ORDER BY dateSubmitted DESC")
  suspend fun getAllFoiaRequests(): List<FoiaRequestEntity>

  @Query("SELECT COUNT(*) FROM foia_requests")
  suspend fun countFoiaRequests(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFoiaRequest(entity: FoiaRequestEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFoiaRequests(entities: List<FoiaRequestEntity>)

  @Query("UPDATE foia_requests SET status = :status WHERE id = :foiaId")
  suspend fun updateFoiaStatus(foiaId: String, status: String)

  // --- Timeline Events ---
  @Query("SELECT * FROM timeline_events ORDER BY eventDate DESC")
  fun observeTimelineEvents(): Flow<List<TimelineEventEntity>>

  @Query("SELECT * FROM timeline_events ORDER BY eventDate DESC")
  suspend fun getAllTimelineEvents(): List<TimelineEventEntity>

  @Query("SELECT COUNT(*) FROM timeline_events")
  suspend fun countTimelineEvents(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTimelineEvent(entity: TimelineEventEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTimelineEvents(entities: List<TimelineEventEntity>)

  // --- Pre-Publication Audits ---
  @Query("SELECT * FROM pre_publication_audits")
  fun observePrePubAudits(): Flow<List<PrePublicationAuditEntity>>

  @Query("SELECT * FROM pre_publication_audits")
  suspend fun getAllPrePubAudits(): List<PrePublicationAuditEntity>

  @Query("SELECT COUNT(*) FROM pre_publication_audits")
  suspend fun countPrePubAudits(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPrePubAudit(entity: PrePublicationAuditEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPrePubAudits(entities: List<PrePublicationAuditEntity>)

  // --- Network Entities & Relations ---
  @Query("SELECT * FROM network_entities")
  suspend fun getAllNetworkEntities(): List<NetworkEntitySqlEntity>

  @Query("SELECT COUNT(*) FROM network_entities")
  suspend fun countNetworkEntities(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertNetworkEntity(entity: NetworkEntitySqlEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertNetworkEntities(entities: List<NetworkEntitySqlEntity>)

  @Query("SELECT * FROM entity_relations")
  suspend fun getAllEntityRelations(): List<EntityRelationSqlEntity>

  @Query("SELECT COUNT(*) FROM entity_relations")
  suspend fun countEntityRelations(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertEntityRelation(entity: EntityRelationSqlEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertEntityRelations(entities: List<EntityRelationSqlEntity>)

  // --- Diagnostics & Panic Wipe ---
  @Transaction
  suspend fun getVaultMetrics(): SqlVaultMetrics {
    return SqlVaultMetrics(
      casesCount = countCases(),
      documentsCount = countDocuments(),
      sourcesCount = countSources(),
      dispatchesCount = countDispatches(),
      foiaCount = countFoiaRequests(),
      timelineCount = countTimelineEvents(),
      auditsCount = countPrePubAudits(),
      entitiesCount = countNetworkEntities(),
      relationsCount = countEntityRelations()
    )
  }

  @Query("DELETE FROM investigation_cases")
  suspend fun clearCases()

  @Query("DELETE FROM vault_documents")
  suspend fun clearDocuments()

  @Query("DELETE FROM whistleblower_sources")
  suspend fun clearSources()

  @Query("DELETE FROM encrypted_dispatches")
  suspend fun clearDispatches()

  @Query("DELETE FROM foia_requests")
  suspend fun clearFoiaRequests()

  @Query("DELETE FROM timeline_events")
  suspend fun clearTimelineEvents()

  @Query("DELETE FROM pre_publication_audits")
  suspend fun clearPrePubAudits()

  @Query("DELETE FROM network_entities")
  suspend fun clearNetworkEntities()

  @Query("DELETE FROM entity_relations")
  suspend fun clearEntityRelations()

  @Transaction
  suspend fun panicWipeAllTables() {
    clearDocuments()
    clearSources()
    clearDispatches()
    clearFoiaRequests()
    clearTimelineEvents()
    clearPrePubAudits()
    clearEntityRelations()
    clearNetworkEntities()
    clearCases()
  }
}
