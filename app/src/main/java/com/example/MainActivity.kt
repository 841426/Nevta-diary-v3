package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.DriveDiaryFileSummary
import java.text.DateFormat
import java.util.Date
import com.example.ui.AppGateState
import com.example.ui.MainTab
import com.example.ui.NevtaViewModel
import com.example.ui.OAuthSetupHelp
import com.example.ui.components.CreateDiaryDialog
import com.example.ui.components.EditDeleteEntryDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AccountSettingsScreen
import com.example.ui.screens.DiaryListScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JoinDiaryScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShareDiaryScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.NevtaDiaryTheme

class MainActivity : ComponentActivity() {

    private val nevtaViewModel: NevtaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        nevtaViewModel.handleDeepLinkUri(intent?.data)

        setContent {
            NevtaDiaryTheme {
                NevtaDiaryRoot(viewModel = nevtaViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        nevtaViewModel.handleDeepLinkUri(intent.data)
    }
}

@Composable
fun NevtaDiaryRoot(
    viewModel: NevtaViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val speechState by viewModel.speechState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val strings = stringsFor(uiState.language)

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onConsentIntentResult(result.data)
    }

    LaunchedEffect(uiState.pendingConsentIntentSender) {
        val sender = uiState.pendingConsentIntentSender
        if (sender != null) {
            consentLauncher.launch(IntentSenderRequest.Builder(sender).build())
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Long
            )
        }
    }

    LaunchedEffect(viewModel, context) {
        viewModel.csvShareEvents.collect { uri ->
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(shareIntent, strings.exportCsv)
            )
        }
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            when (uiState.gateState) {
                AppGateState.LOADING -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                AppGateState.ONBOARDING -> {
                    OnboardingScreen(
                        selectedLanguage = uiState.language,
                        googleSession = uiState.googleSession,
                        isSigningIn = uiState.isSigningIn,
                        onLanguageChange = { lang -> viewModel.setLanguage(lang, showConfirmation = false) },
                        onGoogleSignInClick = { viewModel.signInWithGoogle(context) },
                        onSetupComplete = viewModel::completeOnboarding
                    )
                }

                AppGateState.WELCOME -> {
                    WelcomeScreen(
                        editorName = uiState.editorName,
                        familyTitle = uiState.familyTitle,
                        greeting = viewModel.getTimeBasedGreeting(),
                        onContinue = viewModel::dismissWelcome
                    )
                }

                AppGateState.MAIN -> {
                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = uiState.currentTab == MainTab.HOME,
                                    onClick = { viewModel.selectTab(MainTab.HOME) },
                                    icon = {
                                        Icon(
                                            imageVector = if (uiState.currentTab == MainTab.HOME) {
                                                Icons.Rounded.Home
                                            } else {
                                                Icons.Outlined.Home
                                            },
                                            contentDescription = strings.navHome
                                        )
                                    },
                                    label = { Text(strings.navHome) },
                                    modifier = Modifier.testTag("nav_tab_home")
                                )
                                NavigationBarItem(
                                    selected = uiState.currentTab == MainTab.LIST,
                                    onClick = { viewModel.selectTab(MainTab.LIST) },
                                    icon = {
                                        Icon(
                                            imageVector = if (uiState.currentTab == MainTab.LIST) {
                                                Icons.Rounded.Book
                                            } else {
                                                Icons.Outlined.Book
                                            },
                                            contentDescription = strings.navList
                                        )
                                    },
                                    label = { Text(strings.navList) },
                                    modifier = Modifier.testTag("nav_tab_list")
                                )
                                NavigationBarItem(
                                    selected = uiState.currentTab == MainTab.SETTINGS,
                                    onClick = { viewModel.selectTab(MainTab.SETTINGS) },
                                    icon = {
                                        Icon(
                                            imageVector = if (uiState.currentTab == MainTab.SETTINGS) {
                                                Icons.Rounded.Settings
                                            } else {
                                                Icons.Outlined.Settings
                                            },
                                            contentDescription = strings.navSettings
                                        )
                                    },
                                    label = { Text(strings.navSettings) },
                                    modifier = Modifier.testTag("nav_tab_settings")
                                )
                            }
                        }
                    ) { innerPadding ->
                        when (uiState.currentTab) {
                            MainTab.HOME -> HomeScreen(
                                uiState = uiState,
                                speechState = speechState,
                                onStartVoice = viewModel::startVoiceInput,
                                onStopVoice = viewModel::stopVoiceInput,
                                onNaamChange = viewModel::onNaamChanged,
                                onPataChange = viewModel::onPataChanged,
                                onRakamChange = viewModel::onRakamChanged,
                                onGiftItemChange = viewModel::onGiftItemChanged,
                                onSaveClick = viewModel::saveCurrentEntry,
                                onClearForm = viewModel::clearForm,
                                onEntryClick = viewModel::openEditEntry,
                                onViewAllClick = { viewModel.selectTab(MainTab.LIST) },
                                modifier = Modifier.padding(innerPadding)
                            )

                            MainTab.LIST -> DiaryListScreen(
                                uiState = uiState,
                                onSearchChange = viewModel::onSearchQueryChanged,
                                onRefreshAndSync = { viewModel.syncWithDrive(silent = false) },
                                onEntryClick = viewModel::openEditEntry,
                                onExportPdf = viewModel::exportPdfToUri,
                                onExportCsvOneTap = viewModel::exportOneTapCsvShare,
                                onBackToHome = { viewModel.selectTab(MainTab.HOME) },
                                modifier = Modifier.padding(innerPadding)
                            )

                            MainTab.SETTINGS -> SettingsScreen(
                                uiState = uiState,
                                onLanguageSelected = { lang -> viewModel.setLanguage(lang, showConfirmation = true) },
                                onOpenAccountSettings = viewModel::openAccountSettingsScreen,
                                onUpdateEditorName = viewModel::updateEditorNameInSettings,
                                onUpdateFamilyTitle = viewModel::updateFamilyTitleInSettings,
                                onSyncWithDrive = { viewModel.syncWithDrive(silent = false) },
                                onBackToHome = { viewModel.selectTab(MainTab.HOME) },
                                modifier = Modifier.padding(innerPadding)
                            )
                        }
                    }
                }
            }

            // Account Setting Sub-page (Google Drive & Family Sharing)
            if (uiState.showAccountSettingsScreen) {
                AccountSettingsScreen(
                    uiState = uiState,
                    snackbarHostState = snackbarHostState,
                    onGoogleSignInClick = { viewModel.signInWithGoogle(context) },
                    onGoogleSignOutClick = viewModel::signOutGoogle,
                    onCreateDiaryClick = viewModel::openCreateDiaryDialog,
                    onRestoreFromDriveClick = viewModel::checkAndRestoreFromDrive,
                    onShareDiaryClick = viewModel::openShareScreen,
                    onJoinDiaryClick = viewModel::openJoinScreen,
                    onDisconnectDiaryClick = viewModel::disconnectActiveDiary,
                    onClose = viewModel::closeAccountSettingsScreen
                )
            }

            // Create New Drive Diary Dialog
            if (uiState.showCreateDiaryDialog) {
                CreateDiaryDialog(
                    defaultDiaryName = uiState.familyTitle,
                    isCreating = uiState.isCreatingDiary,
                    onCreate = viewModel::createNewDiary,
                    onDismiss = viewModel::dismissCreateDiaryDialog
                )
            }

            // Edit / Delete Entry Dialog
            uiState.selectedEntryForEdit?.let { selected ->
                EditDeleteEntryDialog(
                    entry = selected,
                    isMutating = uiState.isMutatingEntry,
                    onUpdate = viewModel::updateSelectedEntry,
                    onDelete = viewModel::deleteSelectedEntry,
                    onDismiss = viewModel::dismissEditEntry
                )
            }

            // Host Share Screen (QR + 4-Digit PIN)
            if (uiState.showShareScreen) {
                ShareDiaryScreen(
                    uiState = uiState,
                    onRetryShareSetup = viewModel::prepareShareQrAndPermission,
                    onRegeneratePinQr = viewModel::regenerateSharePinAndQr,
                    onCopyInviteCode = viewModel::notifyInviteCodeCopied,
                    onCreateNewDiaryClick = viewModel::openCreateDiaryDialog,
                    onClose = viewModel::closeShareScreen
                )
            }

            // Relative Join Shared Diary Screen (QR Scanner + PIN + Custom Tab Handshake)
            if (uiState.showJoinScreen) {
                JoinDiaryScreen(
                    uiState = uiState,
                    onSignInClick = { viewModel.signInWithGoogle(context) },
                    onDecryptAndOpenDrive = { code, pin ->
                        viewModel.decryptInviteAndLaunchDriveHandshake(context, code, pin)
                    },
                    onReopenDriveTab = { viewModel.reopenDriveHandshakeTab(context) },
                    onAuthorizeAndSync = { viewModel.verifyAndCompleteJoin() },
                    onResetHandshake = viewModel::resetPendingJoinHandshake,
                    onClose = viewModel::closeJoinScreen
                )
            }

            // OAuth / API Console Setup Diagnostic Dialog
            uiState.oauthSetupHelp?.let { help ->
                OAuthSetupHelpDialog(
                    help = help,
                    onCopyValue = { label, value ->
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
                        viewModel.notifyTextCopied()
                    },
                    onDismiss = viewModel::dismissOAuthSetupHelp
                )
            }

            // Restore Diary Picker Dialog (after reinstall or manual Drive restore)
            if (uiState.availableRestoreDiaries.isNotEmpty()) {
                RestoreDiaryDialog(
                    diaries = uiState.availableRestoreDiaries,
                    onSelectDiary = viewModel::restoreSelectedDriveDiary,
                    onDismiss = viewModel::dismissRestoreDiariesDialog
                )
            }
        }
    }
}

@Composable
private fun RestoreDiaryDialog(
    diaries: List<DriveDiaryFileSummary>,
    onSelectDiary: (DriveDiaryFileSummary) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val dateFormatter = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CloudDownload,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = strings.restoreDialogTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.restoreDialogDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                diaries.forEach { diary ->
                    OutlinedCard(
                        onClick = { onSelectDiary(diary) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_diary_item_${diary.fileId}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = diary.diaryName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (diary.modifiedTimeMs > 0L) {
                                Text(
                                    text = strings.restoreLastUpdated(
                                        dateFormatter.format(Date(diary.modifiedTimeMs))
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_restore_dialog_button")
            ) {
                Text(strings.cancelButton)
            }
        }
    )
}

@Composable
private fun OAuthSetupHelpDialog(
    help: OAuthSetupHelp,
    onCopyValue: (label: String, value: String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.oauthSetupTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.oauthSetupDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.oauthPackageLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(
                                onClick = { onCopyValue(strings.oauthPackageLabel, help.packageName) },
                                modifier = Modifier.testTag("copy_oauth_package_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = strings.oauthCopyButton
                                )
                                Spacer(modifier = Modifier.padding(2.dp))
                                Text(strings.oauthCopyButton)
                            }
                        }
                        SelectionContainer {
                            Text(
                                text = help.packageName,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                            )
                        }
                    }
                }

                if (help.sha1Fingerprint.isNotBlank()) {
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.oauthSha1Label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                TextButton(
                                    onClick = { onCopyValue(strings.oauthSha1Label, help.sha1Fingerprint) },
                                    modifier = Modifier.testTag("copy_oauth_sha1_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = strings.oauthCopyButton
                                    )
                                    Spacer(modifier = Modifier.padding(2.dp))
                                    Text(strings.oauthCopyButton)
                                }
                            }
                            SelectionContainer {
                                Text(
                                    text = help.sha1Fingerprint,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = strings.oauthSetupSteps,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_oauth_help_button")
            ) {
                Text(strings.closeButton)
            }
        }
    )
}
