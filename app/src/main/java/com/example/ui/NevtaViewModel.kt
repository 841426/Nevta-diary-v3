package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.NevtaAiExtractor
import com.example.data.ai.PlaceholderNevtaAiExtractor
import com.example.data.auth.DriveAuthOutcome
import com.example.data.auth.GoogleAuthManager
import com.example.data.auth.SignInOutcome
import com.example.data.crypto.DiaryShareCrypto
import com.example.data.local.EditorPreferences
import com.example.data.local.NevtaDatabase
import com.example.data.model.DriveDiaryFileSummary
import com.example.data.model.GoogleUserSession
import com.example.data.model.NevtaEntry
import com.example.data.model.SaveOutcome
import com.example.data.model.SyncStatus
import com.example.data.network.NetworkMonitor
import com.example.data.remote.GoogleDriveApiService
import com.example.data.repository.CreateDiaryOutcome
import com.example.data.repository.NevtaRepository
import com.example.data.repository.RestoreDiariesOutcome
import com.example.data.repository.SharePermissionOutcome
import com.example.data.repository.SyncOutcome
import com.example.export.NevtaExporter
import com.example.speech.HindiSpeechManager
import com.example.speech.SpeechUiState
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.stringsFor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

enum class MainTab {
    HOME,
    LIST,
    SETTINGS
}

enum class AppGateState {
    LOADING,
    ONBOARDING,
    WELCOME,
    MAIN
}

private enum class DeferredAuthAction {
    NONE,
    SIGN_IN_WITH_PROFILE,
    CREATE_DIARY,
    SHARE_DIARY,
    SYNC_DRIVE,
    JOIN_VERIFY,
    RESTORE_DRIVE
}

data class OAuthSetupHelp(
    val packageName: String,
    val sha1Fingerprint: String,
    val rawError: String
)

data class NevtaUiState(
    val gateState: AppGateState = AppGateState.LOADING,
    val language: AppLanguage = AppLanguage.HINDI,
    val currentTab: MainTab = MainTab.HOME,
    val editorName: String = "",
    val familyTitle: String = "",
    val googleSession: GoogleUserSession = GoogleUserSession("", ""),
    val isSigningIn: Boolean = false,
    val activeDriveFileId: String = "",
    val activeDiaryName: String = "",
    val isDiaryHost: Boolean = false,
    val lastSyncedAtMs: Long = 0L,
    val pendingJoinFileId: String = "",
    val showCreateDiaryDialog: Boolean = false,
    val isCreatingDiary: Boolean = false,
    val showShareScreen: Boolean = false,
    val sharePin: String = "",
    val shareInviteCode: String = "",
    val isEnablingSharePermission: Boolean = false,
    val sharePermissionReady: Boolean = false,
    val shareError: String? = null,
    val showJoinScreen: Boolean = false,
    val isJoiningDiary: Boolean = false,
    val joinError: String? = null,
    val pendingConsentIntentSender: IntentSender? = null,
    val oauthSetupHelp: OAuthSetupHelp? = null,
    val showAccountSettingsScreen: Boolean = false,
    val isRestoringDiaries: Boolean = false,
    val availableRestoreDiaries: List<DriveDiaryFileSummary> = emptyList(),
    val isOnline: Boolean = true,
    val isSyncing: Boolean = false,
    val isSaving: Boolean = false,
    val isExtractingAi: Boolean = false,
    val naamInput: String = "",
    val pataInput: String = "",
    val rakamInput: String = "",
    val giftItemInput: String = "",
    val eventNameInput: String = "",
    val lastSpokenText: String = "",
    val aiNoticeMessage: String? = null,
    val formError: String? = null,
    val searchQuery: String = "",
    val entries: List<NevtaEntry> = emptyList(),
    val filteredEntries: List<NevtaEntry> = emptyList(),
    val lastFiveEntries: List<NevtaEntry> = emptyList(),
    val totalCount: Int = 0,
    val totalAmount: Long = 0L,
    val pendingCount: Int = 0,
    val selectedEntryForEdit: NevtaEntry? = null,
    val isMutatingEntry: Boolean = false
)

class NevtaViewModel(application: Application) : AndroidViewModel(application) {

    private val database = NevtaDatabase.getInstance(application)
    private val driveApi = GoogleDriveApiService()
    private val authManager = GoogleAuthManager(application)
    private val editorPrefs = EditorPreferences(application)
    private val networkMonitor = NetworkMonitor(application)
    private val repository = NevtaRepository(
        dao = database.nevtaDao(),
        driveApi = driveApi,
        authManager = authManager,
        prefs = editorPrefs,
        networkMonitor = networkMonitor
    )
    private val aiExtractor: NevtaAiExtractor = PlaceholderNevtaAiExtractor()
    val speechManager = HindiSpeechManager(application)

    private val _uiState = MutableStateFlow(NevtaUiState())
    val uiState: StateFlow<NevtaUiState> = _uiState.asStateFlow()

    val speechState: StateFlow<SpeechUiState> = speechManager.state

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _csvShareEvents = MutableSharedFlow<Uri>(extraBufferCapacity = 4)
    val csvShareEvents: SharedFlow<Uri> = _csvShareEvents.asSharedFlow()

    private var deferredAction: DeferredAuthAction = DeferredAuthAction.NONE
    private var deferredCreateDiaryName: String = ""

    private fun currentStrings() = stringsFor(_uiState.value.language)

    init {
        viewModelScope.launch {
            val savedLanguage = editorPrefs.languageFlow.first()
            repository.setLanguage(savedLanguage)

            val savedEditor = editorPrefs.editorNameFlow.first()
            val savedFamilyTitle = editorPrefs.familyTitleFlow.first()
            val savedFileId = editorPrefs.activeDriveFileIdFlow.first()
            val savedDiaryName = editorPrefs.activeDiaryNameFlow.first()
            val savedIsHost = editorPrefs.isDiaryHostFlow.first()
            val savedLastSync = editorPrefs.lastSyncedAtFlow.first()
            val savedPendingJoinId = editorPrefs.pendingJoinFileIdFlow.first()

            _uiState.update {
                it.copy(
                    language = savedLanguage,
                    editorName = savedEditor.orEmpty(),
                    familyTitle = savedFamilyTitle,
                    eventNameInput = savedFamilyTitle,
                    activeDriveFileId = savedFileId,
                    activeDiaryName = savedDiaryName,
                    isDiaryHost = savedIsHost,
                    lastSyncedAtMs = savedLastSync,
                    pendingJoinFileId = savedPendingJoinId,
                    gateState = if (savedEditor.isNullOrBlank()) {
                        AppGateState.ONBOARDING
                    } else {
                        AppGateState.WELCOME
                    }
                )
            }

            if (!savedEditor.isNullOrBlank() &&
                savedFileId.isNotBlank() &&
                authManager.session.value.isSignedIn
            ) {
                syncWithDriveInternal(silent = true)
            }
        }

        viewModelScope.launch {
            authManager.session.collect { session ->
                _uiState.update { it.copy(googleSession = session) }
            }
        }

        viewModelScope.launch {
            editorPrefs.languageFlow.collect { lang ->
                repository.setLanguage(lang)
                _uiState.update { it.copy(language = lang) }
            }
        }

        viewModelScope.launch {
            editorPrefs.editorNameFlow.collect { name ->
                if (!name.isNullOrBlank()) {
                    _uiState.update { it.copy(editorName = name) }
                }
            }
        }

        viewModelScope.launch {
            editorPrefs.familyTitleFlow.collect { title ->
                _uiState.update { state ->
                    state.copy(
                        familyTitle = title,
                        eventNameInput = state.eventNameInput.ifBlank { title }
                    )
                }
            }
        }

        viewModelScope.launch {
            editorPrefs.activeDriveFileIdFlow.collect { fileId ->
                _uiState.update { it.copy(activeDriveFileId = fileId) }
            }
        }

        viewModelScope.launch {
            editorPrefs.activeDiaryNameFlow.collect { name ->
                _uiState.update { it.copy(activeDiaryName = name) }
            }
        }

        viewModelScope.launch {
            editorPrefs.isDiaryHostFlow.collect { isHost ->
                _uiState.update { it.copy(isDiaryHost = isHost) }
            }
        }

        viewModelScope.launch {
            editorPrefs.lastSyncedAtFlow.collect { ts ->
                _uiState.update { it.copy(lastSyncedAtMs = ts) }
            }
        }

        viewModelScope.launch {
            editorPrefs.pendingJoinFileIdFlow.collect { pendingId ->
                _uiState.update { it.copy(pendingJoinFileId = pendingId) }
            }
        }

        // Reactive Room ledger + search query
        viewModelScope.launch {
            combine(
                repository.activeEntries,
                _uiState.map { it.searchQuery }.distinctUntilChanged()
            ) { entries, query ->
                entries to query
            }.collect { (entries, query) ->
                val numberedEntries = entries.mapIndexed { idx, entry ->
                    entry.copy(serialNumber = idx + 1)
                }
                val trimmed = query.trim().lowercase()
                val filtered = if (trimmed.isEmpty()) {
                    numberedEntries
                } else {
                    numberedEntries.filter {
                        it.guestName.lowercase().contains(trimmed) ||
                            it.villageOrAddress.lowercase().contains(trimmed) ||
                            it.giftItem.lowercase().contains(trimmed) ||
                            it.eventName.lowercase().contains(trimmed)
                    }
                }
                _uiState.update { state ->
                    state.copy(
                        entries = numberedEntries,
                        filteredEntries = filtered,
                        lastFiveEntries = numberedEntries.takeLast(5).reversed(),
                        totalCount = numberedEntries.size,
                        totalAmount = numberedEntries.sumOf { it.amount.toLong() },
                        pendingCount = numberedEntries.count { it.syncStatus != SyncStatus.SYNCED }
                    )
                }
            }
        }

        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }

        viewModelScope.launch {
            networkMonitor.isOnline
                .filter { it }
                .collect {
                    if (_uiState.value.activeDriveFileId.isNotBlank() &&
                        authManager.session.value.isSignedIn
                    ) {
                        syncWithDriveInternal(silent = true)
                    }
                }
        }
    }

    fun getTimeBasedGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return currentStrings().timeGreeting(hour)
    }

    fun setLanguage(language: AppLanguage, showConfirmation: Boolean = false) {
        repository.setLanguage(language)
        _uiState.update { it.copy(language = language) }
        viewModelScope.launch {
            editorPrefs.saveLanguage(language)
            if (showConfirmation) {
                _snackbarEvents.emit(stringsFor(language).msgLanguageChanged)
            }
        }
    }

    fun completeOnboarding(
        language: AppLanguage,
        name: String,
        familyTitle: String
    ) {
        val trimmedName = name.trim()
        val trimmedTitle = familyTitle.trim().ifEmpty { _uiState.value.familyTitle }
        if (trimmedName.isEmpty()) return

        repository.setLanguage(language)
        viewModelScope.launch {
            editorPrefs.saveLanguage(language)
            editorPrefs.saveEditorName(trimmedName)
            editorPrefs.saveFamilyTitle(trimmedTitle)
            _uiState.update {
                it.copy(
                    language = language,
                    editorName = trimmedName,
                    familyTitle = trimmedTitle,
                    eventNameInput = trimmedTitle,
                    gateState = AppGateState.WELCOME
                )
            }
        }
    }

    fun dismissWelcome() {
        _uiState.update { state ->
            if (state.gateState == AppGateState.WELCOME) {
                state.copy(gateState = AppGateState.MAIN)
            } else {
                state
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun signInWithGoogle(activityContext: Context) {
        val strings = currentStrings()
        viewModelScope.launch {
            _uiState.update { it.copy(isSigningIn = true) }
            when (val outcome = authManager.signInWithGoogle(activityContext)) {
                is SignInOutcome.Success -> {
                    if (_uiState.value.editorName.isBlank() && outcome.session.displayName.isNotBlank()) {
                        editorPrefs.saveEditorName(outcome.session.displayName)
                    }
                    when (val driveAuth = authManager.authorizeDriveScope(activityContext)) {
                        is DriveAuthOutcome.Authorized -> {
                            _uiState.update { it.copy(isSigningIn = false) }
                            _snackbarEvents.emit(strings.msgGoogleSignInSuccess)
                            if (_uiState.value.activeDriveFileId.isNotBlank()) {
                                syncWithDriveInternal(silent = true)
                            } else {
                                tryAutoRestoreDriveDiary(silentIfEmpty = true)
                            }
                        }
                        is DriveAuthOutcome.NeedsResolution -> {
                            deferredAction = DeferredAuthAction.NONE
                            _uiState.update {
                                it.copy(
                                    isSigningIn = false,
                                    pendingConsentIntentSender = driveAuth.intentSender
                                )
                            }
                        }
                        is DriveAuthOutcome.Error -> {
                            if (authManager.session.value.accessToken.isBlank()) {
                                authManager.signOut()
                            }
                            _uiState.update { it.copy(isSigningIn = false) }
                            emitAuthOrGenericError(driveAuth.message)
                        }
                    }
                }
                is SignInOutcome.Cancelled -> {
                    _uiState.update { it.copy(isSigningIn = false) }
                    _snackbarEvents.emit(strings.msgGoogleSignInCancelled)
                }
                is SignInOutcome.Error -> {
                    fallbackToOAuthProfileSignIn(activityContext, outcome.message)
                }
            }
        }
    }

    fun dismissOAuthSetupHelp() {
        _uiState.update { it.copy(oauthSetupHelp = null) }
    }

    fun notifyTextCopied() {
        _snackbarEvents.tryEmit(currentStrings().oauthCopiedMsg)
    }

    private suspend fun emitAuthOrGenericError(rawMessage: String) {
        if (authManager.isApiConsoleRegistrationError(rawMessage)) {
            _uiState.update {
                it.copy(
                    oauthSetupHelp = OAuthSetupHelp(
                        packageName = authManager.getAppPackageName(),
                        sha1Fingerprint = authManager.getAppSigningSha1(),
                        rawError = rawMessage
                    )
                )
            }
        } else {
            _snackbarEvents.emit(rawMessage)
        }
    }

    private suspend fun fallbackToOAuthProfileSignIn(
        activityContext: Context,
        primaryError: String
    ) {
        val strings = currentStrings()
        when (val driveAuth = authManager.authorizeDriveAndProfile(activityContext)) {
            is DriveAuthOutcome.Authorized -> {
                completeProfileSignInFromToken(driveAuth.accessToken, strings)
            }
            is DriveAuthOutcome.NeedsResolution -> {
                deferredAction = DeferredAuthAction.SIGN_IN_WITH_PROFILE
                _uiState.update {
                    it.copy(
                        isSigningIn = false,
                        pendingConsentIntentSender = driveAuth.intentSender
                    )
                }
            }
            is DriveAuthOutcome.Error -> {
                _uiState.update { it.copy(isSigningIn = false) }
                if (authManager.isApiConsoleRegistrationError(driveAuth.message)) {
                    emitAuthOrGenericError(driveAuth.message)
                } else {
                    val message = if (driveAuth.message.equals(primaryError, ignoreCase = true)) {
                        primaryError
                    } else {
                        "$primaryError (${driveAuth.message})"
                    }
                    _snackbarEvents.emit(message)
                }
            }
        }
    }

    private suspend fun completeProfileSignInFromToken(
        accessToken: String,
        strings: com.example.ui.i18n.AppStrings
    ) {
        when (val profileOutcome = authManager.completeSignInFromAccessToken(accessToken)) {
            is SignInOutcome.Success -> {
                if (_uiState.value.editorName.isBlank() && profileOutcome.session.displayName.isNotBlank()) {
                    editorPrefs.saveEditorName(profileOutcome.session.displayName)
                }
                _uiState.update { it.copy(isSigningIn = false) }
                _snackbarEvents.emit(strings.msgGoogleSignInSuccess)
                if (_uiState.value.activeDriveFileId.isNotBlank()) {
                    syncWithDriveInternal(silent = true)
                } else {
                    tryAutoRestoreDriveDiary(silentIfEmpty = true)
                }
            }
            is SignInOutcome.Cancelled -> {
                _uiState.update { it.copy(isSigningIn = false) }
                _snackbarEvents.emit(strings.msgGoogleSignInCancelled)
            }
            is SignInOutcome.Error -> {
                _uiState.update { it.copy(isSigningIn = false) }
                _snackbarEvents.emit(profileOutcome.message)
            }
        }
    }

    fun checkAndRestoreFromDrive() {
        viewModelScope.launch {
            tryAutoRestoreDriveDiary(
                silentIfEmpty = false,
                forceShowPickerForSingle = _uiState.value.activeDriveFileId.isNotBlank()
            )
        }
    }

    fun dismissRestoreDiariesDialog() {
        _uiState.update { it.copy(availableRestoreDiaries = emptyList()) }
    }

    fun restoreSelectedDriveDiary(diary: DriveDiaryFileSummary) {
        val strings = currentStrings()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    availableRestoreDiaries = emptyList(),
                    isRestoringDiaries = true
                )
            }
            when (val res = repository.joinAndSyncSharedDiary(diary.fileId)) {
                is SyncOutcome.Success -> {
                    val resolvedTitle = _uiState.value.activeDiaryName.ifBlank { diary.diaryName }
                    if (_uiState.value.familyTitle.isBlank() && resolvedTitle.isNotBlank()) {
                        editorPrefs.saveFamilyTitle(resolvedTitle)
                    }
                    _uiState.update { it.copy(isRestoringDiaries = false) }
                    _snackbarEvents.emit(
                        strings.msgRestoredDiarySuccess(
                            resolvedTitle.ifBlank { strings.defaultSharedDiaryName },
                            res.mergedCount
                        )
                    )
                }
                is SyncOutcome.NeedsConsent -> {
                    deferredAction = DeferredAuthAction.RESTORE_DRIVE
                    _uiState.update {
                        it.copy(
                            isRestoringDiaries = false,
                            pendingConsentIntentSender = res.intentSender
                        )
                    }
                }
                is SyncOutcome.Offline -> {
                    _uiState.update { it.copy(isRestoringDiaries = false) }
                    _snackbarEvents.emit(strings.errNoInternet)
                }
                is SyncOutcome.NotSignedIn -> {
                    _uiState.update { it.copy(isRestoringDiaries = false) }
                    _snackbarEvents.emit(strings.errSignInRequired)
                }
                is SyncOutcome.NeedsDriveOpenHandshake -> {
                    _uiState.update { it.copy(isRestoringDiaries = false) }
                    _snackbarEvents.emit(strings.msgDriveOpenNeeded)
                }
                is SyncOutcome.Error -> {
                    _uiState.update { it.copy(isRestoringDiaries = false) }
                    emitAuthOrGenericError(res.message)
                }
                is SyncOutcome.NoDiaryConnected -> {
                    _uiState.update { it.copy(isRestoringDiaries = false) }
                }
            }
        }
    }

    private suspend fun tryAutoRestoreDriveDiary(
        silentIfEmpty: Boolean,
        forceShowPickerForSingle: Boolean = false
    ) {
        val strings = currentStrings()
        if (!authManager.session.value.isSignedIn || !networkMonitor.checkCurrentConnectivity()) {
            if (!silentIfEmpty) {
                val err = if (!authManager.session.value.isSignedIn) strings.errSignInRequired else strings.errNoInternet
                _snackbarEvents.emit(err)
            }
            return
        }

        _uiState.update { it.copy(isRestoringDiaries = true) }
        when (val outcome = repository.findDriveDiariesForRestore()) {
            is RestoreDiariesOutcome.Found -> {
                if (outcome.diaries.size == 1 && !forceShowPickerForSingle) {
                    val onlyDiary = outcome.diaries.first()
                    when (val syncOutcome = repository.joinAndSyncSharedDiary(onlyDiary.fileId)) {
                        is SyncOutcome.Success -> {
                            val resolvedTitle = _uiState.value.activeDiaryName.ifBlank { onlyDiary.diaryName }
                            if (_uiState.value.familyTitle.isBlank() && resolvedTitle.isNotBlank()) {
                                editorPrefs.saveFamilyTitle(resolvedTitle)
                            }
                            _uiState.update { it.copy(isRestoringDiaries = false) }
                            _snackbarEvents.emit(
                                strings.msgRestoredDiarySuccess(
                                    resolvedTitle.ifBlank { strings.defaultSharedDiaryName },
                                    syncOutcome.mergedCount
                                )
                            )
                        }
                        is SyncOutcome.NeedsConsent -> {
                            deferredAction = DeferredAuthAction.RESTORE_DRIVE
                            _uiState.update {
                                it.copy(
                                    isRestoringDiaries = false,
                                    pendingConsentIntentSender = syncOutcome.intentSender
                                )
                            }
                        }
                        is SyncOutcome.Error -> {
                            _uiState.update { it.copy(isRestoringDiaries = false) }
                            if (!silentIfEmpty) emitAuthOrGenericError(syncOutcome.message)
                        }
                        else -> {
                            _uiState.update { it.copy(isRestoringDiaries = false) }
                        }
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isRestoringDiaries = false,
                            availableRestoreDiaries = outcome.diaries
                        )
                    }
                }
            }
            is RestoreDiariesOutcome.NoneFound -> {
                _uiState.update { it.copy(isRestoringDiaries = false) }
                if (!silentIfEmpty) {
                    _snackbarEvents.emit(strings.msgNoDriveBackupsFound)
                }
            }
            is RestoreDiariesOutcome.NeedsConsent -> {
                deferredAction = DeferredAuthAction.RESTORE_DRIVE
                _uiState.update {
                    it.copy(
                        isRestoringDiaries = false,
                        pendingConsentIntentSender = outcome.intentSender
                    )
                }
            }
            is RestoreDiariesOutcome.Offline -> {
                _uiState.update { it.copy(isRestoringDiaries = false) }
                if (!silentIfEmpty) _snackbarEvents.emit(strings.errNoInternet)
            }
            is RestoreDiariesOutcome.NotSignedIn -> {
                _uiState.update { it.copy(isRestoringDiaries = false) }
                if (!silentIfEmpty) _snackbarEvents.emit(strings.errSignInRequired)
            }
            is RestoreDiariesOutcome.Error -> {
                _uiState.update { it.copy(isRestoringDiaries = false) }
                if (!silentIfEmpty) emitAuthOrGenericError(outcome.message)
            }
        }
    }

    fun onConsentIntentResult(data: Intent?) {
        val strings = currentStrings()
        val actionToRetry = deferredAction
        val diaryToCreate = deferredCreateDiaryName
        deferredAction = DeferredAuthAction.NONE
        deferredCreateDiaryName = ""
        _uiState.update { it.copy(pendingConsentIntentSender = null) }

        if (actionToRetry == DeferredAuthAction.SIGN_IN_WITH_PROFILE && data == null) {
            viewModelScope.launch {
                _snackbarEvents.emit(strings.msgGoogleSignInCancelled)
            }
            return
        }

        val outcome = authManager.handleAuthorizationIntentResult(data)

        viewModelScope.launch {
            when (outcome) {
                is DriveAuthOutcome.Authorized -> {
                    if (actionToRetry == DeferredAuthAction.SIGN_IN_WITH_PROFILE) {
                        _uiState.update { it.copy(isSigningIn = true) }
                        completeProfileSignInFromToken(outcome.accessToken, strings)
                    } else {
                        _snackbarEvents.emit(strings.msgDriveAuthorized)
                        when (actionToRetry) {
                            DeferredAuthAction.CREATE_DIARY -> if (diaryToCreate.isNotBlank()) {
                                createNewDiary(diaryToCreate)
                            }
                            DeferredAuthAction.SHARE_DIARY -> prepareShareQrAndPermission()
                            DeferredAuthAction.SYNC_DRIVE -> syncWithDriveInternal(silent = false)
                            DeferredAuthAction.JOIN_VERIFY -> verifyAndCompleteJoin()
                            DeferredAuthAction.RESTORE_DRIVE -> tryAutoRestoreDriveDiary(silentIfEmpty = false)
                            DeferredAuthAction.NONE,
                            DeferredAuthAction.SIGN_IN_WITH_PROFILE -> {
                                if (_uiState.value.activeDriveFileId.isNotBlank()) {
                                    syncWithDriveInternal(silent = true)
                                } else {
                                    tryAutoRestoreDriveDiary(silentIfEmpty = true)
                                }
                            }
                        }
                    }
                }
                is DriveAuthOutcome.NeedsResolution -> {
                    deferredAction = actionToRetry
                    deferredCreateDiaryName = diaryToCreate
                    _uiState.update { it.copy(pendingConsentIntentSender = outcome.intentSender) }
                }
                is DriveAuthOutcome.Error -> {
                    if (actionToRetry == DeferredAuthAction.SIGN_IN_WITH_PROFILE &&
                        authManager.session.value.accessToken.isBlank()
                    ) {
                        authManager.signOut()
                    }
                    emitAuthOrGenericError(outcome.message)
                }
            }
        }
    }

    fun signOutGoogle() {
        val strings = currentStrings()
        viewModelScope.launch {
            authManager.signOut()
            _snackbarEvents.emit(strings.msgSignedOut)
        }
    }

    fun openCreateDiaryDialog() {
        _uiState.update { it.copy(showCreateDiaryDialog = true) }
    }

    fun openAccountSettingsScreen() {
        _uiState.update { it.copy(showAccountSettingsScreen = true) }
    }

    fun closeAccountSettingsScreen() {
        _uiState.update { it.copy(showAccountSettingsScreen = false) }
    }

    fun dismissCreateDiaryDialog() {
        _uiState.update { it.copy(showCreateDiaryDialog = false) }
    }

    fun createNewDiary(diaryName: String) {
        val cleanName = diaryName.trim().ifEmpty {
            _uiState.value.familyTitle.ifBlank { "FamilyNevta" }
        }
        val strings = currentStrings()
        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingDiary = true) }
            when (val outcome = repository.createNewDriveDiary(cleanName)) {
                is CreateDiaryOutcome.Created -> {
                    _uiState.update {
                        it.copy(
                            isCreatingDiary = false,
                            showCreateDiaryDialog = false,
                            activeDriveFileId = outcome.fileId,
                            activeDiaryName = outcome.diaryName,
                            isDiaryHost = true
                        )
                    }
                    _snackbarEvents.emit(strings.msgDiaryCreated(outcome.diaryName))
                }
                is CreateDiaryOutcome.NeedsConsent -> {
                    deferredAction = DeferredAuthAction.CREATE_DIARY
                    deferredCreateDiaryName = cleanName
                    _uiState.update {
                        it.copy(
                            isCreatingDiary = false,
                            pendingConsentIntentSender = outcome.intentSender
                        )
                    }
                }
                is CreateDiaryOutcome.Error -> {
                    _uiState.update { it.copy(isCreatingDiary = false) }
                    emitAuthOrGenericError(outcome.message)
                }
            }
        }
    }

    fun disconnectActiveDiary() {
        val strings = currentStrings()
        viewModelScope.launch {
            editorPrefs.clearActiveDiary()
            _uiState.update {
                it.copy(
                    activeDriveFileId = "",
                    activeDiaryName = "",
                    isDiaryHost = false,
                    lastSyncedAtMs = 0L
                )
            }
            _snackbarEvents.emit(strings.msgDiaryDisconnected)
        }
    }

    fun openShareScreen() {
        _uiState.update {
            it.copy(
                showShareScreen = true,
                shareError = null
            )
        }
        if (_uiState.value.activeDriveFileId.isNotBlank()) {
            prepareShareQrAndPermission()
        }
    }

    fun closeShareScreen() {
        _uiState.update { it.copy(showShareScreen = false) }
    }

    fun prepareShareQrAndPermission() {
        val fileId = _uiState.value.activeDriveFileId
        if (fileId.isBlank()) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isEnablingSharePermission = true,
                    sharePermissionReady = false,
                    shareError = null
                )
            }
            when (val res = repository.ensureShareWriterPermission(fileId)) {
                is SharePermissionOutcome.Ready -> {
                    val newPin = DiaryShareCrypto.generateRandomPin()
                    val payload = DiaryShareCrypto.encryptFileId(fileId, newPin)
                    _uiState.update {
                        it.copy(
                            isEnablingSharePermission = false,
                            sharePermissionReady = true,
                            sharePin = newPin,
                            shareInviteCode = payload,
                            shareError = null
                        )
                    }
                }
                is SharePermissionOutcome.NeedsConsent -> {
                    deferredAction = DeferredAuthAction.SHARE_DIARY
                    _uiState.update {
                        it.copy(
                            isEnablingSharePermission = false,
                            pendingConsentIntentSender = res.intentSender
                        )
                    }
                }
                is SharePermissionOutcome.Error -> {
                    _uiState.update {
                        it.copy(
                            isEnablingSharePermission = false,
                            sharePermissionReady = false,
                            shareError = res.message
                        )
                    }
                }
            }
        }
    }

    fun regenerateSharePinAndQr() {
        val fileId = _uiState.value.activeDriveFileId
        if (fileId.isBlank()) return
        val newPin = DiaryShareCrypto.generateRandomPin()
        val payload = DiaryShareCrypto.encryptFileId(fileId, newPin)
        _uiState.update {
            it.copy(
                sharePin = newPin,
                shareInviteCode = payload
            )
        }
    }

    fun notifyInviteCodeCopied() {
        _snackbarEvents.tryEmit(currentStrings().msgInviteCodeCopied)
    }

    fun openJoinScreen() {
        _uiState.update { it.copy(showJoinScreen = true, joinError = null) }
    }

    fun closeJoinScreen() {
        _uiState.update { it.copy(showJoinScreen = false, joinError = null) }
    }

    fun resetPendingJoinHandshake() {
        viewModelScope.launch {
            editorPrefs.savePendingJoinFileId("")
            _uiState.update { it.copy(pendingJoinFileId = "", joinError = null) }
        }
    }

    fun decryptInviteAndLaunchDriveHandshake(
        context: Context,
        rawCode: String,
        pin: String
    ) {
        val strings = currentStrings()
        val session = _uiState.value.googleSession
        if (!session.isSignedIn) {
            _uiState.update { it.copy(joinError = strings.signInBeforeJoiningError) }
            return
        }

        val decrypted = DiaryShareCrypto.decryptFileId(rawCode, pin)
        if (decrypted.isFailure) {
            _uiState.update { it.copy(joinError = strings.invalidPinOrQrError) }
            return
        }

        val fileId = decrypted.getOrThrow()
        verifyAndCompleteJoin(fileId)
    }

    fun reopenDriveHandshakeTab(context: Context) {
        val fileId = _uiState.value.pendingJoinFileId
        val email = _uiState.value.googleSession.email
        if (fileId.isNotBlank() && email.isNotBlank()) {
            launchDriveCustomTab(context, fileId, email)
        }
    }

    private fun launchDriveCustomTab(context: Context, fileId: String, userEmail: String) {
        val driveUrl = Uri.parse(
            "https://drive.google.com/open?id=${Uri.encode(fileId)}&authuser=${Uri.encode(userEmail)}"
        )
        runCatching {
            CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
                .launchUrl(context, driveUrl)
        }.onFailure {
            val fallback = Intent(Intent.ACTION_VIEW, driveUrl)
            runCatching { context.startActivity(fallback) }
        }
    }

    fun handleDeepLinkUri(uri: Uri?) {
        if (uri == null) return
        val isCustomCallback = uri.scheme == "nevtadiary" && uri.host == "drive-connected"
        val isAppLinkCallback = uri.scheme == "https" &&
            uri.host == "nevtadiary.app" &&
            uri.path?.startsWith("/drive-connected") == true

        if (!isCustomCallback && !isAppLinkCallback) return

        val callbackFileId = uri.getQueryParameter("fileId")?.trim().orEmpty()
        val targetFileId = callbackFileId.ifEmpty { _uiState.value.pendingJoinFileId }
        if (targetFileId.isNotBlank()) {
            verifyAndCompleteJoin(targetFileId)
        }
    }

    fun verifyAndCompleteJoin(fileIdOverride: String? = null) {
        val strings = currentStrings()
        val targetFileId = (fileIdOverride ?: _uiState.value.pendingJoinFileId).trim()
        if (targetFileId.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isJoiningDiary = true, joinError = null) }
            when (val outcome = repository.joinAndSyncSharedDiary(targetFileId)) {
                is SyncOutcome.Success -> {
                    editorPrefs.savePendingJoinFileId("")
                    val diaryName = editorPrefs.activeDiaryNameFlow.first()
                        .ifBlank { strings.defaultSharedDiaryName }
                    if (_uiState.value.familyTitle.isBlank() && diaryName.isNotBlank()) {
                        editorPrefs.saveFamilyTitle(diaryName)
                    }
                    _uiState.update {
                        it.copy(
                            isJoiningDiary = false,
                            showJoinScreen = false,
                            showAccountSettingsScreen = false,
                            pendingJoinFileId = "",
                            joinError = null,
                            currentTab = MainTab.LIST
                        )
                    }
                    _snackbarEvents.emit(strings.msgJoinedDiarySuccess(diaryName))
                }
                is SyncOutcome.NeedsConsent -> {
                    editorPrefs.savePendingJoinFileId(targetFileId)
                    deferredAction = DeferredAuthAction.JOIN_VERIFY
                    _uiState.update {
                        it.copy(
                            isJoiningDiary = false,
                            pendingJoinFileId = targetFileId,
                            pendingConsentIntentSender = outcome.intentSender
                        )
                    }
                }
                is SyncOutcome.NeedsDriveOpenHandshake -> {
                    editorPrefs.savePendingJoinFileId(targetFileId)
                    _uiState.update {
                        it.copy(
                            isJoiningDiary = false,
                            pendingJoinFileId = targetFileId,
                            joinError = strings.msgDriveOpenNeeded
                        )
                    }
                }
                is SyncOutcome.NotSignedIn -> {
                    _uiState.update {
                        it.copy(
                            isJoiningDiary = false,
                            joinError = strings.signInBeforeJoiningError
                        )
                    }
                }
                is SyncOutcome.Offline -> {
                    _uiState.update {
                        it.copy(
                            isJoiningDiary = false,
                            joinError = strings.errNoInternet
                        )
                    }
                }
                is SyncOutcome.NoDiaryConnected -> {
                    _uiState.update { it.copy(isJoiningDiary = false) }
                }
                is SyncOutcome.Error -> {
                    _uiState.update {
                        it.copy(
                            isJoiningDiary = false,
                            joinError = outcome.message
                        )
                    }
                }
            }
        }
    }

    fun syncWithDrive(silent: Boolean = false) {
        viewModelScope.launch {
            syncWithDriveInternal(silent)
        }
    }

    private suspend fun syncWithDriveInternal(silent: Boolean) {
        val strings = currentStrings()
        _uiState.update { it.copy(isSyncing = true) }
        val outcome = repository.syncWithDrive()
        _uiState.update { it.copy(isSyncing = false) }

        when (outcome) {
            is SyncOutcome.Success -> {
                if (!silent) {
                    if (outcome.syncedCount > 0) {
                        _snackbarEvents.emit(strings.msgSyncedCount(outcome.syncedCount))
                    } else {
                        _snackbarEvents.emit(strings.msgSyncUpToDate)
                    }
                }
            }
            is SyncOutcome.NeedsConsent -> {
                if (!silent) {
                    deferredAction = DeferredAuthAction.SYNC_DRIVE
                    _uiState.update { it.copy(pendingConsentIntentSender = outcome.intentSender) }
                }
            }
            is SyncOutcome.NeedsDriveOpenHandshake -> {
                if (!silent) {
                    val pendingId = _uiState.value.activeDriveFileId
                    if (pendingId.isNotBlank()) {
                        editorPrefs.savePendingJoinFileId(pendingId)
                    }
                    _snackbarEvents.emit(strings.msgDriveOpenNeeded)
                }
            }
            is SyncOutcome.NotSignedIn -> {
                if (!silent) _snackbarEvents.emit(strings.errSignInRequired)
            }
            is SyncOutcome.Offline -> {
                if (!silent) _snackbarEvents.emit(strings.errNoInternet)
            }
            is SyncOutcome.NoDiaryConnected -> Unit
            is SyncOutcome.Error -> {
                if (!silent) _snackbarEvents.emit(outcome.message)
            }
        }
    }

    fun updateEditorNameInSettings(name: String) {
        val trimmed = name.trim()
        val strings = currentStrings()
        if (trimmed.isEmpty()) {
            _snackbarEvents.tryEmit(strings.msgEnterEditorName)
            return
        }
        viewModelScope.launch {
            editorPrefs.saveEditorName(trimmed)
            _uiState.update { it.copy(editorName = trimmed) }
            _snackbarEvents.tryEmit(strings.msgEditorUpdated(trimmed))
        }
    }

    fun updateFamilyTitleInSettings(title: String) {
        val trimmed = title.trim()
        val strings = currentStrings()
        viewModelScope.launch {
            editorPrefs.saveFamilyTitle(trimmed)
            _uiState.update { it.copy(familyTitle = trimmed, eventNameInput = trimmed) }
            if (trimmed.isEmpty()) {
                _snackbarEvents.tryEmit(strings.msgFamilyTitleRemoved)
            } else {
                _snackbarEvents.tryEmit(strings.msgFamilyTitleSaved(trimmed))
            }
        }
    }

    fun onNaamChanged(value: String) {
        _uiState.update { it.copy(naamInput = value, formError = null) }
    }

    fun onPataChanged(value: String) {
        _uiState.update { it.copy(pataInput = value, formError = null) }
    }

    fun onRakamChanged(value: String) {
        val digitsOnly = value.filter { it.isDigit() }
        _uiState.update { it.copy(rakamInput = digitsOnly, formError = null) }
    }

    fun onGiftItemChanged(value: String) {
        _uiState.update { it.copy(giftItemInput = value, formError = null) }
    }

    fun onEventNameChanged(value: String) {
        _uiState.update { it.copy(eventNameInput = value, formError = null) }
    }

    fun onSearchQueryChanged(query: String) {
        val trimmed = query.trim().lowercase()
        _uiState.update { state ->
            val filtered = if (trimmed.isEmpty()) {
                state.entries
            } else {
                state.entries.filter {
                    it.guestName.lowercase().contains(trimmed) ||
                        it.villageOrAddress.lowercase().contains(trimmed) ||
                        it.giftItem.lowercase().contains(trimmed) ||
                        it.eventName.lowercase().contains(trimmed)
                }
            }
            state.copy(searchQuery = query, filteredEntries = filtered)
        }
    }

    fun startVoiceInput() {
        val lang = _uiState.value.language
        speechManager.clearError()
        speechManager.startListening(lang) { spokenText ->
            handleSpokenText(spokenText)
        }
    }

    fun stopVoiceInput() {
        speechManager.stopListening()
    }

    private fun handleSpokenText(spokenText: String) {
        val lang = _uiState.value.language
        val strings = stringsFor(lang)
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    lastSpokenText = spokenText,
                    isExtractingAi = true,
                    formError = null
                )
            }
            val extraction = aiExtractor.extractFromSpeech(spokenText, lang)
            extraction.onSuccess { result ->
                _uiState.update {
                    it.copy(
                        isExtractingAi = false,
                        naamInput = result.naam,
                        pataInput = result.pata,
                        rakamInput = result.rakam.filter { ch -> ch.isDigit() },
                        aiNoticeMessage = result.noticeMessage
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isExtractingAi = false,
                        formError = err.localizedMessage ?: strings.msgExtractionError
                    )
                }
            }
        }
    }

    fun clearForm() {
        _uiState.update {
            it.copy(
                naamInput = "",
                pataInput = "",
                rakamInput = "",
                giftItemInput = "",
                eventNameInput = it.familyTitle,
                lastSpokenText = "",
                aiNoticeMessage = null,
                formError = null
            )
        }
    }

    fun saveCurrentEntry() {
        val current = _uiState.value
        val strings = stringsFor(current.language)
        val guestName = current.naamInput.trim()
        val village = current.pataInput.trim()
        val amount = current.rakamInput.trim().toIntOrNull()
        val giftItem = current.giftItemInput.trim()
        val eventName = current.eventNameInput.trim().ifBlank { current.familyTitle }

        if (guestName.isEmpty()) {
            _uiState.update { it.copy(formError = strings.msgEnterNameError) }
            return
        }
        if (village.isEmpty()) {
            _uiState.update { it.copy(formError = strings.msgEnterPlaceError) }
            return
        }
        if (amount == null || amount <= 0) {
            _uiState.update { it.copy(formError = strings.msgEnterValidAmountError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, formError = null) }
            val (outcome, syncOutcome) = repository.saveEntryLocallyAndTrySync(
                guestName = guestName,
                villageOrAddress = village,
                amount = amount,
                giftItem = giftItem,
                eventName = eventName,
                addedByName = current.editorName.ifBlank { current.googleSession.displayName.ifBlank { "Editor" } },
                addedByEmail = current.googleSession.email
            )

            _uiState.update {
                it.copy(
                    isSaving = false,
                    naamInput = "",
                    pataInput = "",
                    rakamInput = "",
                    giftItemInput = "",
                    lastSpokenText = "",
                    aiNoticeMessage = null
                )
            }

            if (syncOutcome is SyncOutcome.NeedsConsent) {
                deferredAction = DeferredAuthAction.SYNC_DRIVE
                _uiState.update { it.copy(pendingConsentIntentSender = syncOutcome.intentSender) }
            }

            when (outcome) {
                is SaveOutcome.SavedAndSynced -> {
                    _snackbarEvents.emit(strings.msgSavedSynced(guestName, amount))
                }
                is SaveOutcome.SavedLocallyPending -> {
                    _snackbarEvents.emit(strings.msgSavedOffline(guestName, amount))
                }
                is SaveOutcome.Error -> {
                    _uiState.update { it.copy(formError = outcome.message) }
                }
            }
        }
    }

    fun openEditEntry(entry: NevtaEntry) {
        _uiState.update { it.copy(selectedEntryForEdit = entry) }
    }

    fun dismissEditEntry() {
        _uiState.update { it.copy(selectedEntryForEdit = null) }
    }

    fun updateSelectedEntry(
        guestName: String,
        villageOrAddress: String,
        amountStr: String,
        giftItem: String,
        eventName: String
    ) {
        val entry = _uiState.value.selectedEntryForEdit ?: return
        val strings = currentStrings()
        val cleanName = guestName.trim()
        val cleanPlace = villageOrAddress.trim()
        val amount = amountStr.trim().toIntOrNull()

        if (cleanName.isEmpty() || cleanPlace.isEmpty() || amount == null || amount <= 0) {
            _snackbarEvents.tryEmit(strings.msgEnterValidEditFields)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingEntry = true) }
            val (result, syncOutcome) = repository.updateEntryLocallyAndTrySync(
                existing = entry,
                guestName = cleanName,
                villageOrAddress = cleanPlace,
                amount = amount,
                giftItem = giftItem,
                eventName = eventName
            )
            _uiState.update { it.copy(isMutatingEntry = false, selectedEntryForEdit = null) }
            if (syncOutcome is SyncOutcome.NeedsConsent) {
                deferredAction = DeferredAuthAction.SYNC_DRIVE
                _uiState.update { it.copy(pendingConsentIntentSender = syncOutcome.intentSender) }
            }
            if (result.isSuccess) {
                _snackbarEvents.emit(strings.msgEntryUpdated)
            }
        }
    }

    fun deleteSelectedEntry() {
        val entry = _uiState.value.selectedEntryForEdit ?: return
        val strings = currentStrings()
        viewModelScope.launch {
            _uiState.update { it.copy(isMutatingEntry = true) }
            val (result, syncOutcome) = repository.deleteEntryLocallyAndTrySync(entry)
            _uiState.update { it.copy(isMutatingEntry = false, selectedEntryForEdit = null) }
            if (syncOutcome is SyncOutcome.NeedsConsent) {
                deferredAction = DeferredAuthAction.SYNC_DRIVE
                _uiState.update { it.copy(pendingConsentIntentSender = syncOutcome.intentSender) }
            }
            if (result.isSuccess) {
                _snackbarEvents.emit(strings.msgEntryDeleted)
            }
        }
    }

    fun exportOneTapCsvShare() {
        val state = _uiState.value
        val strings = stringsFor(state.language)
        viewModelScope.launch {
            runCatching {
                NevtaExporter.exportCsvToCacheUri(
                    context = getApplication(),
                    entries = state.entries,
                    diaryTitle = state.activeDiaryName.ifBlank { state.familyTitle },
                    language = state.language
                )
            }.onSuccess { uri ->
                _csvShareEvents.emit(uri)
                _snackbarEvents.emit(strings.msgCsvReadyToShare)
            }.onFailure {
                _snackbarEvents.emit(strings.msgCsvFailed(it.localizedMessage.orEmpty()))
            }
        }
    }

    fun exportPdfToUri(uri: Uri) {
        val state = _uiState.value
        val strings = stringsFor(state.language)
        viewModelScope.launch {
            runCatching {
                val app = getApplication<Application>()
                val stream = app.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException(strings.msgFileOpenError)
                val title = state.activeDiaryName.ifBlank { state.familyTitle }
                NevtaExporter.exportToPdf(app, stream, state.entries, title, state.language)
            }.onSuccess {
                _snackbarEvents.emit(strings.msgPdfSaved)
            }.onFailure {
                _snackbarEvents.emit(strings.msgPdfFailed(it.localizedMessage.orEmpty()))
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.destroy()
        networkMonitor.unregister()
    }
}
