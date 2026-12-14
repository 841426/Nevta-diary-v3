package com.example.data.repository

import android.content.IntentSender
import com.example.data.auth.DriveAuthOutcome
import com.example.data.auth.GoogleAuthManager
import com.example.data.local.EditorPreferences
import com.example.data.local.NevtaDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.DriveCreateResult
import com.example.data.model.DriveDiaryFileSummary
import com.example.data.model.DriveDiaryLedger
import com.example.data.model.DriveDownloadResult
import com.example.data.model.DriveListResult
import com.example.data.model.DriveUploadResult
import com.example.data.model.NevtaEntry
import com.example.data.model.SaveOutcome
import com.example.data.model.SyncStatus
import com.example.data.network.NetworkMonitor
import com.example.data.remote.DiaryMerger
import com.example.data.remote.GoogleDriveApiService
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

sealed interface SyncOutcome {
    data class Success(val syncedCount: Int, val mergedCount: Int) : SyncOutcome
    data object NoDiaryConnected : SyncOutcome
    data object NotSignedIn : SyncOutcome
    data object Offline : SyncOutcome
    data class NeedsConsent(val intentSender: IntentSender) : SyncOutcome
    data object NeedsDriveOpenHandshake : SyncOutcome
    data class Error(val message: String) : SyncOutcome
}

sealed interface CreateDiaryOutcome {
    data class Created(val fileId: String, val diaryName: String) : CreateDiaryOutcome
    data class NeedsConsent(val intentSender: IntentSender) : CreateDiaryOutcome
    data class Error(val message: String) : CreateDiaryOutcome
}

sealed interface SharePermissionOutcome {
    data class Ready(val fileId: String) : SharePermissionOutcome
    data class NeedsConsent(val intentSender: IntentSender) : SharePermissionOutcome
    data class Error(val message: String) : SharePermissionOutcome
}

sealed interface RestoreDiariesOutcome {
    data class Found(val diaries: List<DriveDiaryFileSummary>) : RestoreDiariesOutcome
    data object NoneFound : RestoreDiariesOutcome
    data object NotSignedIn : RestoreDiariesOutcome
    data object Offline : RestoreDiariesOutcome
    data class NeedsConsent(val intentSender: IntentSender) : RestoreDiariesOutcome
    data class Error(val message: String) : RestoreDiariesOutcome
}

class NevtaRepository(
    private val dao: NevtaDao,
    private val driveApi: GoogleDriveApiService,
    private val authManager: GoogleAuthManager,
    private val prefs: EditorPreferences,
    private val networkMonitor: NetworkMonitor
) {
    private val syncMutex = Mutex()

    @Volatile
    private var currentLanguage: AppLanguage = AppLanguage.HINDI

    fun setLanguage(language: AppLanguage) {
        currentLanguage = language
    }

    val activeEntries: Flow<List<NevtaEntry>> = dao.observeActiveEntries().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun saveEntryLocallyAndTrySync(
        guestName: String,
        villageOrAddress: String,
        amount: Int,
        giftItem: String,
        eventName: String,
        addedByName: String,
        addedByEmail: String
    ): Pair<SaveOutcome, SyncOutcome?> {
        val now = System.currentTimeMillis()
        val entry = NevtaEntry(
            entryId = UUID.randomUUID().toString(),
            guestName = guestName.trim(),
            villageOrAddress = villageOrAddress.trim(),
            amount = amount,
            giftItem = giftItem.trim(),
            eventName = eventName.trim(),
            timestamp = now,
            createdAt = now,
            addedByEmail = addedByEmail.trim(),
            addedByName = addedByName.trim(),
            syncStatus = SyncStatus.PENDING,
            isDeleted = false
        )
        dao.upsertEntry(entry.toEntity())

        val activeFileId = prefs.activeDriveFileIdFlow.first()
        if (activeFileId.isBlank() ||
            !authManager.session.value.isSignedIn ||
            !networkMonitor.checkCurrentConnectivity()
        ) {
            return SaveOutcome.SavedLocallyPending to null
        }

        val syncResult = syncWithDrive()
        return if (syncResult is SyncOutcome.Success) {
            SaveOutcome.SavedAndSynced to syncResult
        } else {
            SaveOutcome.SavedLocallyPending to syncResult
        }
    }

    suspend fun updateEntryLocallyAndTrySync(
        existing: NevtaEntry,
        guestName: String,
        villageOrAddress: String,
        amount: Int,
        giftItem: String,
        eventName: String
    ): Pair<Result<Unit>, SyncOutcome?> {
        val updated = existing.copy(
            guestName = guestName.trim(),
            villageOrAddress = villageOrAddress.trim(),
            amount = amount,
            giftItem = giftItem.trim(),
            eventName = eventName.trim(),
            timestamp = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING
        )
        dao.upsertEntry(updated.toEntity())

        val activeFileId = prefs.activeDriveFileIdFlow.first()
        if (activeFileId.isBlank() ||
            !authManager.session.value.isSignedIn ||
            !networkMonitor.checkCurrentConnectivity()
        ) {
            return Result.success(Unit) to null
        }
        val syncResult = syncWithDrive()
        return Result.success(Unit) to syncResult
    }

    suspend fun deleteEntryLocallyAndTrySync(entry: NevtaEntry): Pair<Result<Unit>, SyncOutcome?> {
        val tombstone = entry.copy(
            timestamp = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING,
            isDeleted = true
        )
        dao.upsertEntry(tombstone.toEntity())

        val activeFileId = prefs.activeDriveFileIdFlow.first()
        if (activeFileId.isBlank() ||
            !authManager.session.value.isSignedIn ||
            !networkMonitor.checkCurrentConnectivity()
        ) {
            return Result.success(Unit) to null
        }
        val syncResult = syncWithDrive()
        return Result.success(Unit) to syncResult
    }

    suspend fun createNewDriveDiary(diaryName: String): CreateDiaryOutcome = syncMutex.withLock {
        val strings = stringsFor(currentLanguage)
        if (!networkMonitor.checkCurrentConnectivity()) {
            return@withLock CreateDiaryOutcome.Error(strings.errNoInternet)
        }
        val session = authManager.session.value
        if (!session.isSignedIn) {
            return@withLock CreateDiaryOutcome.Error(strings.errSignInRequired)
        }

        val token = when (val auth = authManager.getValidAccessToken(forceRefresh = false)) {
            is DriveAuthOutcome.Authorized -> auth.accessToken
            is DriveAuthOutcome.NeedsResolution -> return@withLock CreateDiaryOutcome.NeedsConsent(auth.intentSender)
            is DriveAuthOutcome.Error -> return@withLock CreateDiaryOutcome.Error(auth.message)
        }

        val currentLocal = dao.getAllEntriesIncludingDeleted().map { it.toDomain() }
        var result = driveApi.createDiaryFile(
            accessToken = token,
            diaryName = diaryName,
            ownerEmail = session.email,
            initialEntries = currentLocal.map { it.copy(syncStatus = SyncStatus.SYNCED) }
        )

        if (result is DriveCreateResult.Unauthorized) {
            val refreshed = when (val auth2 = authManager.getValidAccessToken(forceRefresh = true)) {
                is DriveAuthOutcome.Authorized -> auth2.accessToken
                is DriveAuthOutcome.NeedsResolution -> return@withLock CreateDiaryOutcome.NeedsConsent(auth2.intentSender)
                is DriveAuthOutcome.Error -> return@withLock CreateDiaryOutcome.Error(auth2.message)
            }
            result = driveApi.createDiaryFile(
                accessToken = refreshed,
                diaryName = diaryName,
                ownerEmail = session.email,
                initialEntries = currentLocal.map { it.copy(syncStatus = SyncStatus.SYNCED) }
            )
        }

        when (result) {
            is DriveCreateResult.Success -> {
                prefs.saveActiveDiary(result.fileId, result.diaryName, isHost = true)
                prefs.saveLastSyncedAt(System.currentTimeMillis())
                if (currentLocal.isNotEmpty()) {
                    dao.replaceWithMergedSnapshot(
                        currentLocal.map { it.copy(syncStatus = SyncStatus.SYNCED).toEntity() }
                    )
                }
                CreateDiaryOutcome.Created(result.fileId, result.diaryName)
            }
            is DriveCreateResult.Unauthorized -> CreateDiaryOutcome.Error(strings.errDriveUnauthorized)
            is DriveCreateResult.Error -> CreateDiaryOutcome.Error(result.message)
        }
    }

    suspend fun ensureShareWriterPermission(fileId: String): SharePermissionOutcome {
        val strings = stringsFor(currentLanguage)
        if (!networkMonitor.checkCurrentConnectivity()) {
            return SharePermissionOutcome.Error(strings.errNoInternet)
        }
        val token = when (val auth = authManager.getValidAccessToken(forceRefresh = false)) {
            is DriveAuthOutcome.Authorized -> auth.accessToken
            is DriveAuthOutcome.NeedsResolution -> return SharePermissionOutcome.NeedsConsent(auth.intentSender)
            is DriveAuthOutcome.Error -> return SharePermissionOutcome.Error(auth.message)
        }

        val attempt = driveApi.grantAnyoneWriterPermission(token, fileId)
        if (attempt.isSuccess) return SharePermissionOutcome.Ready(fileId)

        if (attempt.exceptionOrNull() is GoogleDriveApiService.UnauthorizedException) {
            val refreshed = when (val auth2 = authManager.getValidAccessToken(forceRefresh = true)) {
                is DriveAuthOutcome.Authorized -> auth2.accessToken
                is DriveAuthOutcome.NeedsResolution -> return SharePermissionOutcome.NeedsConsent(auth2.intentSender)
                is DriveAuthOutcome.Error -> return SharePermissionOutcome.Error(auth2.message)
            }
            val retry = driveApi.grantAnyoneWriterPermission(refreshed, fileId)
            return if (retry.isSuccess) {
                SharePermissionOutcome.Ready(fileId)
            } else {
                SharePermissionOutcome.Error(retry.exceptionOrNull()?.localizedMessage ?: strings.errSharePermissionFailed)
            }
        }
        return SharePermissionOutcome.Error(
            attempt.exceptionOrNull()?.localizedMessage ?: strings.errSharePermissionFailed
        )
    }

    suspend fun findDriveDiariesForRestore(): RestoreDiariesOutcome {
        val strings = stringsFor(currentLanguage)
        val session = authManager.session.value
        if (!session.isSignedIn) return RestoreDiariesOutcome.NotSignedIn
        if (!networkMonitor.checkCurrentConnectivity()) return RestoreDiariesOutcome.Offline

        val token = when (val auth = authManager.getValidAccessToken(forceRefresh = false)) {
            is DriveAuthOutcome.Authorized -> auth.accessToken
            is DriveAuthOutcome.NeedsResolution -> return RestoreDiariesOutcome.NeedsConsent(auth.intentSender)
            is DriveAuthOutcome.Error -> return RestoreDiariesOutcome.Error(auth.message)
        }

        var listResult = driveApi.listAppDiaryFiles(token)
        if (listResult is DriveListResult.Unauthorized) {
            val refreshed = when (val auth2 = authManager.getValidAccessToken(forceRefresh = true)) {
                is DriveAuthOutcome.Authorized -> auth2.accessToken
                is DriveAuthOutcome.NeedsResolution -> return RestoreDiariesOutcome.NeedsConsent(auth2.intentSender)
                is DriveAuthOutcome.Error -> return RestoreDiariesOutcome.Error(auth2.message)
            }
            listResult = driveApi.listAppDiaryFiles(refreshed)
        }

        return when (listResult) {
            is DriveListResult.Success -> if (listResult.files.isEmpty()) {
                RestoreDiariesOutcome.NoneFound
            } else {
                RestoreDiariesOutcome.Found(listResult.files)
            }
            is DriveListResult.Unauthorized -> RestoreDiariesOutcome.Error(strings.errDriveUnauthorized)
            is DriveListResult.Error -> RestoreDiariesOutcome.Error(listResult.message)
        }
    }

    suspend fun joinAndSyncSharedDiary(fileId: String): SyncOutcome {
        val cleanId = fileId.trim()
        if (cleanId.isEmpty()) return SyncOutcome.NoDiaryConnected
        return syncSpecificFile(
            fileId = cleanId,
            saveAsJoinedOnSuccess = true
        )
    }

    suspend fun syncWithDrive(): SyncOutcome {
        val activeFileId = prefs.activeDriveFileIdFlow.first()
        if (activeFileId.isBlank()) return SyncOutcome.NoDiaryConnected
        return syncSpecificFile(
            fileId = activeFileId,
            saveAsJoinedOnSuccess = false
        )
    }

    private suspend fun syncSpecificFile(
        fileId: String,
        saveAsJoinedOnSuccess: Boolean
    ): SyncOutcome = syncMutex.withLock {
        val strings = stringsFor(currentLanguage)
        val session = authManager.session.value
        if (!session.isSignedIn) return@withLock SyncOutcome.NotSignedIn
        if (!networkMonitor.checkCurrentConnectivity()) return@withLock SyncOutcome.Offline

        var token = when (val auth = authManager.getValidAccessToken(forceRefresh = false)) {
            is DriveAuthOutcome.Authorized -> auth.accessToken
            is DriveAuthOutcome.NeedsResolution -> return@withLock SyncOutcome.NeedsConsent(auth.intentSender)
            is DriveAuthOutcome.Error -> return@withLock SyncOutcome.Error(auth.message)
        }

        val storedDiaryName = prefs.activeDiaryNameFlow.first()
        var downloadResult = driveApi.downloadDiaryLedger(token, fileId, storedDiaryName)

        if (downloadResult is DriveDownloadResult.Unauthorized) {
            token = when (val auth2 = authManager.getValidAccessToken(forceRefresh = true)) {
                is DriveAuthOutcome.Authorized -> auth2.accessToken
                is DriveAuthOutcome.NeedsResolution -> return@withLock SyncOutcome.NeedsConsent(auth2.intentSender)
                is DriveAuthOutcome.Error -> return@withLock SyncOutcome.Error(auth2.message)
            }
            downloadResult = driveApi.downloadDiaryLedger(token, fileId, storedDiaryName)
        }

        if (downloadResult is DriveDownloadResult.ForbiddenOrNotOpened) {
            val publicDownload = driveApi.downloadSharedPublicDiaryLedger(fileId, storedDiaryName)
            if (publicDownload is DriveDownloadResult.Success || publicDownload is DriveDownloadResult.Error) {
                downloadResult = publicDownload
            }
        }

        val remoteSuccess = when (downloadResult) {
            is DriveDownloadResult.Success -> downloadResult
            is DriveDownloadResult.Unauthorized -> return@withLock SyncOutcome.Error(strings.errDriveUnauthorized)
            is DriveDownloadResult.ForbiddenOrNotOpened -> return@withLock SyncOutcome.NeedsDriveOpenHandshake
            is DriveDownloadResult.Error -> return@withLock SyncOutcome.Error(downloadResult.message)
        }

        val localEntries = dao.getAllEntriesIncludingDeleted().map { it.toDomain() }
        val pendingBeforeCount = localEntries.count { it.syncStatus == SyncStatus.PENDING }
        val mergedEntries = DiaryMerger.merge(
            localEntries = localEntries,
            remoteEntries = remoteSuccess.ledger.entries
        )

        val resolvedDiaryName = remoteSuccess.diaryName
            .ifBlank { storedDiaryName }
            .ifBlank { strings.defaultSharedDiaryName }

        val isOwner = remoteSuccess.ledger.createdByEmail.isNotBlank() &&
            remoteSuccess.ledger.createdByEmail.equals(session.email, ignoreCase = true)

        // Upload merged snapshot if we have pending local changes OR merged set differs from remote
        var uploadBlockedByDriveFileScope = false
        val needsUpload = pendingBeforeCount > 0 || mergedEntries.size != remoteSuccess.ledger.entries.size
        if (needsUpload) {
            val updatedLedger = DriveDiaryLedger(
                schemaVersion = remoteSuccess.ledger.schemaVersion.coerceAtLeast(1),
                diaryName = resolvedDiaryName,
                createdByEmail = remoteSuccess.ledger.createdByEmail.ifBlank { session.email },
                updatedAt = System.currentTimeMillis(),
                entries = mergedEntries
            )
            var uploadResult = driveApi.uploadDiaryLedger(token, fileId, updatedLedger)
            if (uploadResult is DriveUploadResult.Unauthorized) {
                token = when (val auth2 = authManager.getValidAccessToken(forceRefresh = true)) {
                    is DriveAuthOutcome.Authorized -> auth2.accessToken
                    is DriveAuthOutcome.NeedsResolution -> return@withLock SyncOutcome.NeedsConsent(auth2.intentSender)
                    is DriveAuthOutcome.Error -> return@withLock SyncOutcome.Error(auth2.message)
                }
                uploadResult = driveApi.uploadDiaryLedger(token, fileId, updatedLedger)
            }
            when (uploadResult) {
                is DriveUploadResult.Success -> Unit
                is DriveUploadResult.Unauthorized -> return@withLock SyncOutcome.Error(strings.errDriveUnauthorized)
                is DriveUploadResult.ForbiddenOrNotOpened -> {
                    // Joined family member cannot patch host's Drive file under drive.file scope;
                    // still persist the pulled remote entries locally while preserving local pending status.
                    uploadBlockedByDriveFileScope = true
                }
                is DriveUploadResult.Error -> return@withLock SyncOutcome.Error(uploadResult.message)
            }
        }

        val entriesToPersist = if (uploadBlockedByDriveFileScope) {
            val remoteById = remoteSuccess.ledger.entries.associateBy { it.entryId }
            val localById = localEntries.associateBy { it.entryId }
            mergedEntries.map { merged ->
                val remoteEntry = remoteById[merged.entryId]
                val localEntry = localById[merged.entryId]
                val isStillPendingUpload = localEntry != null &&
                    localEntry.syncStatus == SyncStatus.PENDING &&
                    (remoteEntry == null || localEntry.timestamp > remoteEntry.timestamp)
                if (isStillPendingUpload) {
                    merged.copy(syncStatus = SyncStatus.PENDING)
                } else {
                    merged
                }
            }
        } else {
            mergedEntries
        }

        dao.replaceWithMergedSnapshot(entriesToPersist.map { it.toEntity() })
        if (saveAsJoinedOnSuccess) {
            prefs.saveActiveDiary(fileId, resolvedDiaryName, isHost = isOwner)
        }
        prefs.saveLastSyncedAt(System.currentTimeMillis())

        SyncOutcome.Success(
            syncedCount = if (uploadBlockedByDriveFileScope) 0 else pendingBeforeCount,
            mergedCount = entriesToPersist.count { !it.isDeleted }
        )
    }
}
