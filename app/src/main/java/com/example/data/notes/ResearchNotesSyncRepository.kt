package com.example.data.notes

import android.content.Context
import com.example.R
import com.example.data.cloud.OperationType
import com.example.data.cloud.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import java.util.UUID
import javax.crypto.SecretKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class NotesSyncSummary(
  val uploadedCount: Int,
  val pulledCount: Int
)

/**
 * Offline-First repository with Zero-Knowledge Local Room Encryption and
 * authenticated Firestore encrypted blob synchronization.
 * All note fields are AES-256-GCM encrypted before writing to SQLite or Firestore.
 */
class ResearchNotesSyncRepository(
  private val dao: ResearchNoteDao,
  private val firestore: FirebaseFirestore? = null,
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

  companion object {
    fun create(context: Context, firestore: FirebaseFirestore? = null): ResearchNotesSyncRepository {
      val database = ResearchNotesDatabase.getInstance(context)
      val db = firestore ?: FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
      )
      return ResearchNotesSyncRepository(database.researchNoteDao(), db)
    }
  }

  private fun requireSignedInUid(): String {
    return Firebase.auth.currentUser?.uid
      ?: throw IllegalStateException("Google Sign-In required before accessing Firestore notes.")
  }

  /**
   * Observes research notes for a specific project from Room as a reactive Flow.
   * If a masterKey is provided, transparently decrypts notes in-memory.
   */
  fun observeDecryptedNotes(projectId: String, masterKey: SecretKey?): Flow<List<DecryptedResearchNote>> {
    return dao.observeNotesByProject(projectId).map { rawEntities ->
      rawEntities.map { entity ->
        if (masterKey != null) {
          RoomEncryptionTransformer.decryptFromStorage(entity, masterKey)
        } else {
          DecryptedResearchNote(
            id = entity.id,
            projectId = entity.projectId,
            title = "[ENCRYPTED NOTE // VAULT LOCKED]",
            content = "[AES-256-GCM CIPHERTEXT AT REST: ${entity.content.take(32)}...]",
            tags = emptyList(),
            isEncrypted = true,
            syncStatus = entity.syncStatus,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt
          )
        }
      }
    }
  }

  /**
   * Realtime observation of cloud encrypted notes for a signed-in user.
   * Mirrors incoming encrypted records into Room so multi-device edits appear live.
   */
  fun observeCloudNotes(projectId: String, userId: String): Flow<Result<List<FirestoreResearchNote>>> = flow {
    val db = firestore
    if (db == null || userId.isBlank() || Firebase.auth.currentUser?.uid != userId) {
      emit(Result.success(emptyList()))
      return@flow
    }
    val path = "users/$userId/research_notes"
    emitAll(
      db.collection("users")
        .document(userId)
        .collection("research_notes")
        .whereEqualTo("projectId", projectId)
        .snapshots()
        .map { snapshot ->
          val remoteNotes = snapshot.toObjects(
            FirestoreResearchNote::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
          )
          remoteNotes.forEach { remote ->
            if (remote.id.isNotBlank() && remote.encrypted) {
              val existingLocal = dao.getNoteById(remote.id)
              val remoteUpdatedMs = remote.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
              if (existingLocal == null ||
                (existingLocal.syncStatus != ResearchNoteEntity.SYNC_STATUS_PENDING &&
                  remoteUpdatedMs >= existingLocal.updatedAt)
              ) {
                dao.upsertNote(
                  ResearchNoteEntity(
                    id = remote.id,
                    projectId = remote.projectId,
                    title = remote.title,
                    content = remote.content,
                    tags = remote.tags.firstOrNull().orEmpty(),
                    isEncrypted = true,
                    syncStatus = ResearchNoteEntity.SYNC_STATUS_SYNCED,
                    createdAt = remote.createdAt?.toDate()?.time ?: remoteUpdatedMs,
                    updatedAt = remoteUpdatedMs
                  )
                )
              }
            }
          }
          Result.success(remoteNotes)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && Firebase.auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          emit(Result.failure(firestoreError ?: error))
        }
    )
  }

  suspend fun ensureInitialSeedNote(
    projectId: String,
    title: String,
    content: String,
    tags: List<String>,
    masterKey: SecretKey
  ) = withContext(ioDispatcher) {
    if (dao.countNotesByProject(projectId) == 0) {
      saveEncryptedNote(projectId, title, content, tags, masterKey)
    }
  }

  /**
   * Saves a research note with AES-256-GCM encryption at rest in local Room database
   * and pushes the encrypted payload to Firestore when authenticated.
   */
  suspend fun saveEncryptedNote(
    projectId: String,
    title: String,
    content: String,
    tags: List<String>,
    masterKey: SecretKey,
    userId: String? = null
  ): DecryptedResearchNote = withContext(ioDispatcher) {
    val noteId = UUID.randomUUID().toString()
    val now = System.currentTimeMillis()
    val plainNote = DecryptedResearchNote(
      id = noteId,
      projectId = projectId,
      title = title,
      content = content,
      tags = tags,
      isEncrypted = true,
      syncStatus = ResearchNoteEntity.SYNC_STATUS_PENDING,
      createdAt = now,
      updatedAt = now
    )

    val encryptedEntity = RoomEncryptionTransformer.encryptForStorage(plainNote, masterKey)
    dao.upsertNote(encryptedEntity)

    if (firestore != null && !userId.isNullOrBlank() && Firebase.auth.currentUser?.uid == userId) {
      val pushResult = pushNoteToFirestore(encryptedEntity, userId)
      if (pushResult.isSuccess) {
        dao.updateSyncStatus(noteId, ResearchNoteEntity.SYNC_STATUS_SYNCED)
        return@withContext plainNote.copy(syncStatus = ResearchNoteEntity.SYNC_STATUS_SYNCED)
      }
    }

    return@withContext plainNote
  }

  /**
   * Pushes all pending encrypted notes to Firestore and pulls remote encrypted notes.
   */
  suspend fun syncPendingAndPullFromCloud(
    projectId: String,
    userId: String
  ): Result<NotesSyncSummary> = withContext(ioDispatcher) {
    val db = firestore ?: return@withContext Result.failure(
      IllegalStateException("Firestore instance not initialized.")
    )
    var currentPath = "users/$userId/research_notes"
    return@withContext try {
      val uid = requireSignedInUid()
      require(uid == userId) { "Authenticated user mismatch." }

      var uploaded = 0
      val pending = dao.getPendingSyncNotes()
      for (note in pending) {
        currentPath = "users/$uid/research_notes/${note.id}"
        val pushRes = pushNoteToFirestore(note, uid)
        if (pushRes.isSuccess) {
          dao.updateSyncStatus(note.id, ResearchNoteEntity.SYNC_STATUS_SYNCED)
          uploaded++
        } else {
          pushRes.exceptionOrNull()?.let { throw it }
        }
      }

      currentPath = "users/$uid/research_notes"
      val remoteSnapshot = db.collection("users")
        .document(uid)
        .collection("research_notes")
        .whereEqualTo("projectId", projectId)
        .get()
        .await()

      val remoteNotes = remoteSnapshot.toObjects(
        FirestoreResearchNote::class.java,
        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
      )
      var pulled = 0
      for (remote in remoteNotes) {
        if (remote.id.isNotBlank() && remote.encrypted) {
          val local = dao.getNoteById(remote.id)
          val remoteUpdated = remote.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
          if (local == null ||
            (local.syncStatus != ResearchNoteEntity.SYNC_STATUS_PENDING && remoteUpdated > local.updatedAt)
          ) {
            dao.upsertNote(
              ResearchNoteEntity(
                id = remote.id,
                projectId = remote.projectId,
                title = remote.title,
                content = remote.content,
                tags = remote.tags.firstOrNull().orEmpty(),
                isEncrypted = true,
                syncStatus = ResearchNoteEntity.SYNC_STATUS_SYNCED,
                createdAt = remote.createdAt?.toDate()?.time ?: remoteUpdated,
                updatedAt = remoteUpdated
              )
            )
            pulled++
          }
        }
      }
      Result.success(NotesSyncSummary(uploadedCount = uploaded, pulledCount = pulled))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, currentPath)
      Result.failure(e)
    }
  }

  /**
   * Pushes an encrypted Room note entity to the user's Firestore subcollection.
   * Never writes "id"; uses FieldValue.serverTimestamp() and preserves immutable createdAt on updates.
   */
  private suspend fun pushNoteToFirestore(note: ResearchNoteEntity, userId: String): Result<Unit> {
    val db = firestore ?: return Result.failure(IllegalStateException("Firestore unavailable"))
    val noteRef = db.collection("users")
      .document(userId)
      .collection("research_notes")
      .document(note.id)
    val docPath = noteRef.path

    return try {
      require(note.isEncrypted) { "Refusing to push unencrypted note to Firestore." }
      val encryptedTags = if (note.tags.isNotBlank()) listOf(note.tags.take(512)) else emptyList()
      val existingDoc = noteRef.get().await()

      if (existingDoc.exists()) {
        noteRef.update(
          mapOf(
            "title" to note.title.take(4096),
            "content" to note.content.take(200000),
            "tags" to encryptedTags,
            "encrypted" to true,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      } else {
        noteRef.set(
          mapOf(
            "userId" to userId,
            "projectId" to note.projectId,
            "title" to note.title.take(4096),
            "content" to note.content.take(200000),
            "tags" to encryptedTags,
            "encrypted" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  /**
   * Deletes a note locally and removes from Firestore.
   */
  suspend fun deleteNote(noteId: String, userId: String? = null): Result<Unit> = withContext(ioDispatcher) {
    dao.deleteNotePermanently(noteId)

    if (firestore != null && !userId.isNullOrBlank() && Firebase.auth.currentUser?.uid == userId) {
      val docRef = firestore.collection("users")
        .document(userId)
        .collection("research_notes")
        .document(noteId)
      return@withContext try {
        docRef.delete().await()
        Result.success(Unit)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, docRef.path)
        Result.failure(e)
      }
    }
    Result.success(Unit)
  }
}
