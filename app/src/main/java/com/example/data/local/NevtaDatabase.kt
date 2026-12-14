package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [NevtaEntity::class], version = 2, exportSchema = false)
abstract class NevtaDatabase : RoomDatabase() {
    abstract fun nevtaDao(): NevtaDao

    companion object {
        @Volatile
        private var INSTANCE: NevtaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS nevta_entries_new (
                        entryId TEXT NOT NULL PRIMARY KEY,
                        guestName TEXT NOT NULL,
                        villageOrAddress TEXT NOT NULL,
                        amount INTEGER NOT NULL,
                        giftItem TEXT NOT NULL,
                        eventName TEXT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        addedByEmail TEXT NOT NULL,
                        addedByName TEXT NOT NULL,
                        syncStatus TEXT NOT NULL,
                        isDeleted INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO nevta_entries_new (
                        entryId, guestName, villageOrAddress, amount, giftItem, eventName,
                        timestamp, createdAt, addedByEmail, addedByName, syncStatus, isDeleted
                    )
                    SELECT
                        COALESCE(NULLIF(remoteId, ''), 'legacy-' || localId || '-' || createdAt),
                        naam,
                        pata,
                        rakam,
                        '',
                        '',
                        createdAt,
                        createdAt,
                        '',
                        addedBy,
                        CASE WHEN syncStatus = 'SYNCED' THEN 'SYNCED' ELSE 'PENDING' END,
                        0
                    FROM nevta_entries
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE nevta_entries")
                db.execSQL("ALTER TABLE nevta_entries_new RENAME TO nevta_entries")
            }
        }

        fun getInstance(context: Context): NevtaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NevtaDatabase::class.java,
                    "nevta_diary_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
