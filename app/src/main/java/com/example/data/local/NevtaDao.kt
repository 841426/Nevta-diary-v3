package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NevtaDao {

    @Query("SELECT * FROM nevta_entries WHERE isDeleted = 0 ORDER BY createdAt ASC, entryId ASC")
    fun observeActiveEntries(): Flow<List<NevtaEntity>>

    @Query("SELECT * FROM nevta_entries ORDER BY createdAt ASC, entryId ASC")
    suspend fun getAllEntriesIncludingDeleted(): List<NevtaEntity>

    @Query("SELECT COUNT(*) FROM nevta_entries WHERE syncStatus != 'SYNCED'")
    suspend fun getPendingCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: NevtaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<NevtaEntity>)

    @Update
    suspend fun updateEntry(entry: NevtaEntity)

    @Query("DELETE FROM nevta_entries")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceWithMergedSnapshot(mergedEntries: List<NevtaEntity>) {
        clearAll()
        if (mergedEntries.isNotEmpty()) {
            upsertAll(mergedEntries)
        }
    }
}
