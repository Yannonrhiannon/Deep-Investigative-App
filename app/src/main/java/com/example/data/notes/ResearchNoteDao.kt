package com.example.data.notes

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) for local Room operations on research notes.
 */
@Dao
interface ResearchNoteDao {
  @Query("SELECT * FROM research_notes WHERE projectId = :projectId AND syncStatus != 'DELETED' ORDER BY updatedAt DESC")
  fun observeNotesByProject(projectId: String): Flow<List<ResearchNoteEntity>>

  @Query("SELECT COUNT(*) FROM research_notes WHERE projectId = :projectId AND syncStatus != 'DELETED'")
  suspend fun countNotesByProject(projectId: String): Int

  @Query("SELECT * FROM research_notes WHERE id = :noteId LIMIT 1")
  suspend fun getNoteById(noteId: String): ResearchNoteEntity?

  @Query("SELECT * FROM research_notes WHERE syncStatus = 'PENDING'")
  suspend fun getPendingSyncNotes(): List<ResearchNoteEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertNote(note: ResearchNoteEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(notes: List<ResearchNoteEntity>)

  @Update
  suspend fun updateNote(note: ResearchNoteEntity)

  @Query("UPDATE research_notes SET syncStatus = :newStatus WHERE id = :noteId")
  suspend fun updateSyncStatus(noteId: String, newStatus: String)

  @Query("DELETE FROM research_notes WHERE id = :noteId")
  suspend fun deleteNotePermanently(noteId: String)

  @Query("DELETE FROM research_notes WHERE projectId = :projectId")
  suspend fun deleteAllForProject(projectId: String)
}
