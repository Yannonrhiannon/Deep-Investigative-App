package com.example.data.notes

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room Entity representing a project research note stored locally on device.
 * Includes sync metadata for synchronization with Firebase Firestore.
 */
@Entity(tableName = "research_notes")
data class ResearchNoteEntity(
  @PrimaryKey
  val id: String,
  val projectId: String,
  val title: String,
  val content: String,
  val tags: String,
  val isEncrypted: Boolean = false,
  val syncStatus: String = SYNC_STATUS_PENDING,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis()
) {
  companion object {
    const val SYNC_STATUS_SYNCED = "SYNCED"
    const val SYNC_STATUS_PENDING = "PENDING"
    const val SYNC_STATUS_DELETED = "DELETED"
  }
}
