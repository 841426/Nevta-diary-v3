package com.example.data.model

import java.util.UUID

enum class SyncStatus {
    PENDING,
    SYNCED
}

data class NevtaEntry(
    val entryId: String = UUID.randomUUID().toString(),
    val serialNumber: Int = 0,
    val guestName: String,
    val villageOrAddress: String,
    val amount: Int,
    val giftItem: String = "",
    val eventName: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val createdAt: Long = timestamp,
    val addedByEmail: String = "",
    val addedByName: String = "",
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val isDeleted: Boolean = false
)

data class GoogleUserSession(
    val email: String,
    val displayName: String,
    val accessToken: String = "",
    val tokenObtainedAtMs: Long = 0L
) {
    val isSignedIn: Boolean get() = email.isNotBlank()

    fun isAccessTokenFresh(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (accessToken.isBlank() || tokenObtainedAtMs <= 0L) return false
        // Refresh proactively after 50 minutes (access tokens typically expire at 60 min)
        return (nowMs - tokenObtainedAtMs) < 50L * 60L * 1000L
    }
}

data class DriveDiaryLedger(
    val schemaVersion: Int = 1,
    val diaryName: String = "",
    val createdByEmail: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val entries: List<NevtaEntry> = emptyList()
)

sealed interface DriveCreateResult {
    data class Success(val fileId: String, val diaryName: String) : DriveCreateResult
    data object Unauthorized : DriveCreateResult
    data class Error(val message: String, val isNetworkError: Boolean = false) : DriveCreateResult
}

sealed interface DriveDownloadResult {
    data class Success(
        val diaryName: String,
        val ledger: DriveDiaryLedger
    ) : DriveDownloadResult
    data object Unauthorized : DriveDownloadResult
    data object ForbiddenOrNotOpened : DriveDownloadResult
    data class Error(val message: String, val isNetworkError: Boolean = false) : DriveDownloadResult
}

sealed interface DriveUploadResult {
    data object Success : DriveUploadResult
    data object Unauthorized : DriveUploadResult
    data object ForbiddenOrNotOpened : DriveUploadResult
    data class Error(val message: String, val isNetworkError: Boolean = false) : DriveUploadResult
}

sealed interface SaveOutcome {
    data object SavedAndSynced : SaveOutcome
    data object SavedLocallyPending : SaveOutcome
    data class Error(val message: String) : SaveOutcome
}

data class DriveDiaryFileSummary(
    val fileId: String,
    val diaryName: String,
    val fileName: String,
    val modifiedTimeMs: Long = 0L
)

sealed interface DriveListResult {
    data class Success(val files: List<DriveDiaryFileSummary>) : DriveListResult
    data object Unauthorized : DriveListResult
    data class Error(val message: String, val isNetworkError: Boolean = false) : DriveListResult
}
