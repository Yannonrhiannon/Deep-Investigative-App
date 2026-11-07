package com.example.data.notes

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Room Database providing on-device structured caching for project research notes.
 */
@Database(
  entities = [ResearchNoteEntity::class],
  version = 1,
  exportSchema = false
)
abstract class ResearchNotesDatabase : RoomDatabase() {
  abstract fun researchNoteDao(): ResearchNoteDao

  companion object {
    @Volatile
    private var INSTANCE: ResearchNotesDatabase? = null

    fun getInstance(context: Context): ResearchNotesDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          ResearchNotesDatabase::class.java,
          "veritas_research_notes.db"
        ).fallbackToDestructiveMigration().build()
        INSTANCE = instance
        instance
      }
    }
  }
}
