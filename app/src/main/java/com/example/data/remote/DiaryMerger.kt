package com.example.data.remote

import com.example.data.model.DriveDiaryLedger
import com.example.data.model.NevtaEntry
import com.example.data.model.SyncStatus
import org.json.JSONArray
import org.json.JSONObject

object DiaryMerger {

    /**
     * Conflict-free merge by unique `entryId`:
     * - Every entry present on either side is preserved.
     * - When both local and remote contain the same `entryId`, the version with the latest `timestamp` wins.
     * - If timestamps tie, local edits/tombstones win deterministically.
     * - `createdAt` preserves the earliest creation time so serial numbering stays stable across devices.
     */
    fun merge(
        localEntries: List<NevtaEntry>,
        remoteEntries: List<NevtaEntry>
    ): List<NevtaEntry> {
        val remoteById = remoteEntries.associateBy { it.entryId }
        val localById = localEntries.associateBy { it.entryId }
        val allIds = LinkedHashSet<String>().apply {
            addAll(remoteById.keys)
            addAll(localById.keys)
        }

        val merged = mutableListOf<NevtaEntry>()
        for (id in allIds) {
            val local = localById[id]
            val remote = remoteById[id]
            val chosen = when {
                local != null && remote != null -> {
                    val earliestCreated = minOf(local.createdAt, remote.createdAt)
                    val winner = when {
                        local.timestamp > remote.timestamp -> local
                        remote.timestamp > local.timestamp -> remote
                        local.syncStatus == SyncStatus.PENDING -> local
                        local.isDeleted != remote.isDeleted -> if (local.isDeleted) local else remote
                        else -> remote
                    }
                    winner.copy(
                        createdAt = earliestCreated,
                        syncStatus = SyncStatus.SYNCED
                    )
                }
                local != null -> local.copy(syncStatus = SyncStatus.SYNCED)
                else -> remote!!.copy(syncStatus = SyncStatus.SYNCED)
            }
            merged.add(chosen)
        }

        return merged.sortedWith(compareBy<NevtaEntry> { it.createdAt }.thenBy { it.entryId })
    }

    fun toJsonString(ledger: DriveDiaryLedger): String {
        val root = JSONObject().apply {
            put("schemaVersion", ledger.schemaVersion)
            put("diaryName", ledger.diaryName)
            put("createdByEmail", ledger.createdByEmail)
            put("updatedAt", ledger.updatedAt)
            val arr = JSONArray()
            ledger.entries.forEach { entry ->
                arr.put(
                    JSONObject().apply {
                        put("entryId", entry.entryId)
                        put("guestName", entry.guestName)
                        put("villageOrAddress", entry.villageOrAddress)
                        put("amount", entry.amount)
                        put("giftItem", entry.giftItem)
                        put("eventName", entry.eventName)
                        put("timestamp", entry.timestamp)
                        put("createdAt", entry.createdAt)
                        put("addedByEmail", entry.addedByEmail)
                        put("addedByName", entry.addedByName)
                        put("syncStatus", SyncStatus.SYNCED.name)
                        put("isDeleted", entry.isDeleted)
                    }
                )
            }
            put("entries", arr)
        }
        return root.toString(2)
    }

    fun fromJsonString(rawJson: String, fallbackDiaryName: String = ""): DriveDiaryLedger {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return DriveDiaryLedger(diaryName = fallbackDiaryName)
        }
        val root = JSONObject(trimmed)
        val diaryName = root.optString("diaryName", fallbackDiaryName).trim().ifEmpty { fallbackDiaryName }
        val createdByEmail = root.optString("createdByEmail", "").trim()
        val updatedAt = root.optLong("updatedAt", System.currentTimeMillis())
        val schemaVersion = root.optInt("schemaVersion", 1)

        val entries = mutableListOf<NevtaEntry>()
        val arr = root.optJSONArray("entries")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("entryId", "").trim()
                if (id.isEmpty()) continue
                val ts = obj.optLong("timestamp", System.currentTimeMillis())
                val created = obj.optLong("createdAt", ts)
                entries.add(
                    NevtaEntry(
                        entryId = id,
                        guestName = obj.optString("guestName", "").trim(),
                        villageOrAddress = obj.optString("villageOrAddress", "").trim(),
                        amount = obj.optInt("amount", 0),
                        giftItem = obj.optString("giftItem", "").trim(),
                        eventName = obj.optString("eventName", "").trim(),
                        timestamp = ts,
                        createdAt = created,
                        addedByEmail = obj.optString("addedByEmail", "").trim(),
                        addedByName = obj.optString("addedByName", "").trim(),
                        syncStatus = SyncStatus.SYNCED,
                        isDeleted = obj.optBoolean("isDeleted", false)
                    )
                )
            }
        }
        return DriveDiaryLedger(
            schemaVersion = schemaVersion,
            diaryName = diaryName,
            createdByEmail = createdByEmail,
            updatedAt = updatedAt,
            entries = entries
        )
    }
}
