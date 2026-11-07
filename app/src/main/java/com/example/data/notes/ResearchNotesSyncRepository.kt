package com.example.data.notes

import android.content.Context
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.util.UUID
import javax.crypto.SecretKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Production Offline-First repository architecture with Zero-Knowledge Local Room Encryption.
 * All research notes are encrypted at rest using AES-256-GCM before writing to the local SQLite database.
 */
class ResearchNotesSyncRepository(
  private val dao: ResearchNoteDao,
  private val firestore: FirebaseFirestore? = null,
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

  companion object {
    fun create(context: Context, firestore: FirebaseFirestore? = null): ResearchNotesSyncRepository {
      val database = ResearchNotesDatabase.getInstance(context)
      return ResearchNotesSyncRepository(database.researchNoteDao(), firestore)
    }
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
          // Vault locked: return encrypted placeholder state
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
   * Saves a research note with AES-256-GCM encryption at rest in local Room database.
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
    val plainNote = DecryptedResearchNote(
      id = noteId,
      projectId = projectId,
      title = title,
      content = content,
      tags = tags,
      isEncrypted = true,
      syncStatus = ResearchNoteEntity.SYNC_STATUS_PENDING,
      createdAt = System.currentTimeMillis(),
      updatedAt = System.currentTimeMillis()
    )

    // 1. Encrypt at rest and save to local Room SQLite
    val encryptedEntity = RoomEncryptionTransformer.encryptForStorage(plainNote, masterKey)
    dao.upsertNote(encryptedEntity)

    // 2. Synchronize to Firestore if connected
    if (firestore != null && !userId.isNullOrBlank()) {
      try {
        pushNoteToFirestore(encryptedEntity, userId)
        dao.updateSyncStatus(noteId, ResearchNoteEntity.SYNC_STATUS_SYNCED)
      } catch (_: Exception) {
        // Stays PENDING in Room
      }
    }

    return@withContext plainNote
  }

  /**
   * Pushes a note entity to the user's Firestore collection.
   */
  private suspend fun pushNoteToFirestore(note: ResearchNoteEntity, userId: String) {
    val db = firestore ?: return
    val noteRef = db.collection("users")
      .document(userId)
      .collection("research_notes")
      .document(note.id)

    val payload = hashMapOf(
      "id" to note.id,
      "userId" to userId,
      "projectId" to note.projectId,
      "title" to note.title,
      "content" to note.content,
      "tags" to note.tags.split(",").map { it.trim() }.filter { it.isNotBlank() },
      "isEncrypted" to note.isEncrypted,
      "createdAt" to Timestamp(note.createdAt / 1000, 0),
      "updatedAt" to Timestamp(note.updatedAt / 1000, 0)
    )

    noteRef.set(payload, SetOptions.merge()).await()
  }

  /**
   * Deletes a note locally and removes from Firestore.
   */
  suspend fun deleteNote(noteId: String, userId: String? = null) = withContext(ioDispatcher) {
    dao.deleteNotePermanently(noteId)

    if (firestore != null && !userId.isNullOrBlank()) {
      try {
        firestore.collection("users")
          .document(userId)
          .collection("research_notes")
          .document(noteId)
          .delete()
          .await()
      } catch (_: Exception) {}
    }
  }
}
