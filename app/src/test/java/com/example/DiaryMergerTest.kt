package com.example

import com.example.data.model.NevtaEntry
import com.example.data.model.SyncStatus
import com.example.data.remote.DiaryMerger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiaryMergerTest {

    @Test
    fun mergesConcurrentEntriesFromHostAndRelativeWithoutOverwrite() {
        val localEntry = NevtaEntry(
            entryId = "entry-local-1",
            guestName = "Ramesh Yadav",
            villageOrAddress = "Hajipur",
            amount = 501,
            giftItem = "Envelope",
            eventName = "Wedding",
            timestamp = 2000L,
            createdAt = 2000L,
            addedByEmail = "relative@example.com",
            addedByName = "Relative",
            syncStatus = SyncStatus.PENDING
        )
        val remoteEntry = NevtaEntry(
            entryId = "entry-remote-1",
            guestName = "Sita Devi",
            villageOrAddress = "Patna",
            amount = 1101,
            giftItem = "Saree",
            eventName = "Wedding",
            timestamp = 1500L,
            createdAt = 1500L,
            addedByEmail = "host@example.com",
            addedByName = "Host",
            syncStatus = SyncStatus.SYNCED
        )

        val merged = DiaryMerger.merge(listOf(localEntry), listOf(remoteEntry))
        assertEquals(2, merged.size)
        assertEquals("entry-remote-1", merged[0].entryId)
        assertEquals("entry-local-1", merged[1].entryId)
        assertTrue(merged.all { it.syncStatus == SyncStatus.SYNCED })
    }

    @Test
    fun resolvesSameEntryIdConflictByLatestTimestampAndPreservesEarliestCreatedAt() {
        val remoteOlder = NevtaEntry(
            entryId = "shared-1",
            guestName = "Mohan Singh",
            villageOrAddress = "Mahnar",
            amount = 501,
            timestamp = 1000L,
            createdAt = 1000L,
            syncStatus = SyncStatus.SYNCED
        )
        val localNewerEdit = NevtaEntry(
            entryId = "shared-1",
            guestName = "Mohan Singh",
            villageOrAddress = "Mahnar Bazar",
            amount = 1101,
            timestamp = 3000L,
            createdAt = 1500L,
            syncStatus = SyncStatus.PENDING
        )

        val merged = DiaryMerger.merge(listOf(localNewerEdit), listOf(remoteOlder))
        assertEquals(1, merged.size)
        assertEquals(1101, merged.first().amount)
        assertEquals("Mahnar Bazar", merged.first().villageOrAddress)
        assertEquals(1000L, merged.first().createdAt)
        assertEquals(SyncStatus.SYNCED, merged.first().syncStatus)
    }

    @Test
    fun preservesTombstoneDeleteWhenNewer() {
        val remoteExisting = NevtaEntry(
            entryId = "del-1",
            guestName = "Ashok",
            villageOrAddress = "Vaishali",
            amount = 251,
            timestamp = 1000L,
            createdAt = 1000L,
            isDeleted = false
        )
        val localDeleted = remoteExisting.copy(
            timestamp = 2500L,
            isDeleted = true,
            syncStatus = SyncStatus.PENDING
        )

        val merged = DiaryMerger.merge(listOf(localDeleted), listOf(remoteExisting))
        assertEquals(1, merged.size)
        assertTrue(merged.first().isDeleted)
    }

    @Test
    fun pendingLocalEditWinsTieTimestampOverSyncedRemote() {
        val remote = NevtaEntry(
            entryId = "tie-1",
            guestName = "Suresh",
            villageOrAddress = "Patna",
            amount = 501,
            timestamp = 5000L,
            createdAt = 4000L,
            syncStatus = SyncStatus.SYNCED
        )
        val localPending = remote.copy(
            amount = 1001,
            syncStatus = SyncStatus.PENDING
        )

        val merged = DiaryMerger.merge(listOf(localPending), listOf(remote))
        assertEquals(1, merged.size)
        assertEquals(1001, merged.first().amount)
        assertEquals(SyncStatus.SYNCED, merged.first().syncStatus)
    }
}
