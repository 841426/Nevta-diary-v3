package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.NevtaEntry
import com.example.data.model.SyncStatus

@Entity(tableName = "nevta_entries")
data class NevtaEntity(
    @PrimaryKey val entryId: String,
    val guestName: String,
    val villageOrAddress: String,
    val amount: Int,
    val giftItem: String = "",
    val eventName: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val createdAt: Long = timestamp,
    val addedByEmail: String = "",
    val addedByName: String = "",
    val syncStatus: String = SyncStatus.PENDING.name,
    val isDeleted: Boolean = false
)

fun NevtaEntity.toDomain(): NevtaEntry {
    val status = runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.PENDING)
    return NevtaEntry(
        entryId = entryId,
        guestName = guestName,
        villageOrAddress = villageOrAddress,
        amount = amount,
        giftItem = giftItem,
        eventName = eventName,
        timestamp = timestamp,
        createdAt = createdAt,
        addedByEmail = addedByEmail,
        addedByName = addedByName,
        syncStatus = status,
        isDeleted = isDeleted
    )
}

fun NevtaEntry.toEntity(): NevtaEntity = NevtaEntity(
    entryId = entryId,
    guestName = guestName,
    villageOrAddress = villageOrAddress,
    amount = amount,
    giftItem = giftItem,
    eventName = eventName,
    timestamp = timestamp,
    createdAt = createdAt,
    addedByEmail = addedByEmail,
    addedByName = addedByName,
    syncStatus = syncStatus.name,
    isDeleted = isDeleted
)
