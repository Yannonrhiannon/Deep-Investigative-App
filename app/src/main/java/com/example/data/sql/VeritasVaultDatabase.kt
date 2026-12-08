package com.example.data.sql

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Primary SQLite Room Database for the Veritas investigative workspace.
 * All sensitive fields across the 7 investigative tables are AES-256-GCM encrypted
 * before hitting SQLite storage.
 */
@Database(
  entities = [
    InvestigationCaseEntity::class,
    VaultDocumentEntity::class,
    WhistleblowerSourceEntity::class,
    EncryptedDispatchEntity::class,
    FoiaRequestEntity::class,
    TimelineEventEntity::class,
    PrePublicationAuditEntity::class,
    NetworkEntitySqlEntity::class,
    EntityRelationSqlEntity::class
  ],
  version = 2,
  exportSchema = false
)
abstract class VeritasVaultDatabase : RoomDatabase() {
  abstract fun vaultSqlDao(): VaultSqlDao

  companion object {
    const val DB_NAME = "veritas_vault_encrypted.db"

    @Volatile
    private var INSTANCE: VeritasVaultDatabase? = null

    fun getInstance(context: Context): VeritasVaultDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          VeritasVaultDatabase::class.java,
          DB_NAME
        ).fallbackToDestructiveMigration(dropAllTables = true).build()
        INSTANCE = instance
        instance
      }
    }
  }
}
