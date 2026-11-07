package com.example.data.notes

import com.example.crypto.CryptoEngine
import javax.crypto.SecretKey

/**
 * Encrypted data model stored at rest in the SQLite Room database.
 * Encrypts title, research content, and source tags using authenticated AES-256-GCM
 * with a unique 96-bit initialization vector (IV) and 128-bit authentication tag per note.
 */
data class DecryptedResearchNote(
  val id: String,
  val projectId: String,
  val title: String,
  val content: String,
  val tags: List<String>,
  val isEncrypted: Boolean = true,
  val syncStatus: String = ResearchNoteEntity.SYNC_STATUS_PENDING,
  val sha256Checksum: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Data Encryption Layer for Room database.
 * Guarantees zero plaintext exposure on local flash storage.
 */
object RoomEncryptionTransformer {

  /**
   * Encrypts a plaintext research note into an encrypted Room entity before persisting to disk.
   */
  fun encryptForStorage(
    note: DecryptedResearchNote,
    masterKey: SecretKey
  ): ResearchNoteEntity {
    val titleEncrypted = CryptoEngine.encryptStringToBase64(note.title, masterKey)
    val contentEncrypted = CryptoEngine.encryptStringToBase64(note.content, masterKey)
    val tagsEncrypted = CryptoEngine.encryptStringToBase64(note.tags.joinToString(","), masterKey)
    val checksum = CryptoEngine.computeSha256(note.content.toByteArray(Charsets.UTF_8))

    return ResearchNoteEntity(
      id = note.id,
      projectId = note.projectId,
      title = titleEncrypted,
      content = contentEncrypted,
      tags = tagsEncrypted,
      isEncrypted = true,
      syncStatus = note.syncStatus,
      createdAt = note.createdAt,
      updatedAt = note.updatedAt
    )
  }

  /**
   * Decrypts an encrypted Room entity retrieved from disk using the in-memory master key.
   */
  fun decryptFromStorage(
    entity: ResearchNoteEntity,
    masterKey: SecretKey
  ): DecryptedResearchNote {
    return if (entity.isEncrypted) {
      val titlePlain = try {
        CryptoEngine.decryptStringFromBase64(entity.title, masterKey)
      } catch (_: Exception) {
        "[ENCRYPTED TITLE - KEY LOCKED]"
      }

      val contentPlain = try {
        CryptoEngine.decryptStringFromBase64(entity.content, masterKey)
      } catch (_: Exception) {
        "[ENCRYPTED CONTENT - AES-256-GCM AT REST]"
      }

      val tagsPlain = try {
        CryptoEngine.decryptStringFromBase64(entity.tags, masterKey)
          .split(",")
          .map { it.trim() }
          .filter { it.isNotBlank() }
      } catch (_: Exception) {
        emptyList()
      }

      val checksum = CryptoEngine.computeSha256(contentPlain.toByteArray(Charsets.UTF_8))

      DecryptedResearchNote(
        id = entity.id,
        projectId = entity.projectId,
        title = titlePlain,
        content = contentPlain,
        tags = tagsPlain,
        isEncrypted = true,
        syncStatus = entity.syncStatus,
        sha256Checksum = checksum,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt
      )
    } else {
      // Unencrypted legacy fallback
      DecryptedResearchNote(
        id = entity.id,
        projectId = entity.projectId,
        title = entity.title,
        content = entity.content,
        tags = entity.tags.split(",").map { it.trim() }.filter { it.isNotBlank() },
        isEncrypted = false,
        syncStatus = entity.syncStatus,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt
      )
    }
  }
}
