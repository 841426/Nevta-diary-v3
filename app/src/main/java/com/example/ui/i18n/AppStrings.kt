package com.example.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val nativeLabel: String) {
    HINDI("hi", "हिन्दी"),
    ENGLISH("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: HINDI
    }
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { HindiStrings }

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.HINDI -> HindiStrings
    AppLanguage.ENGLISH -> EnglishStrings
}

interface AppStrings {
    val language: AppLanguage
    val appName: String

    // Language Selector
    val chooseLanguageTitle: String
    val chooseLanguageSubtitle: String
    val appLanguageCardTitle: String
    val appLanguageCardDesc: String

    // Bottom Navigation
    val navHome: String
    val navList: String
    val navSettings: String

    // Onboarding
    val onboardingTitle: String
    val onboardingSubtitle: String
    val editorNameLabel: String
    val editorNamePlaceholder: String
    val familyTitleOptionalLabel: String
    val familyTitlePlaceholder: String
    val googleDriveOptionalTitle: String
    val googleDriveOptionalDesc: String
    val continueButton: String
    val errEnterEditorName: String

    // Welcome Screen
    val welcomeMessage: String
    val tapToContinue: String
    fun greetUser(editorName: String): String
    fun timeGreeting(hourOfDay: Int): String

    // Google Account & Top Sync Pill
    val signInWithGoogle: String
    val signingIn: String
    val signOut: String
    fun signedInAccountLine(name: String, email: String): String
    val notSignedInLabel: String
    val syncStatusSyncedToDrive: String
    val syncStatusSyncing: String
    fun syncStatusOfflinePending(count: Int): String
    fun syncStatusOnlinePending(count: Int): String
    val syncStatusLocalOnly: String
    val syncStatusOffline: String
    val refreshSyncContentDesc: String
    val shareQrPinShort: String
    val joinDiaryShort: String
    val createNewDiaryButton: String

    // Home Screen
    fun editorByline(name: String): String
    val offlineBanner: String
    val micPermissionDenied: String
    val micStopContentDesc: String
    val micStartContentDesc: String
    val micListening: String
    val micInstruction: String
    val extractingDetails: String
    fun heardPrefix(spoken: String): String
    val nevtaDetailsHeader: String
    val clearFormContentDesc: String
    val fieldName: String
    val fieldNamePlaceholder: String
    val fieldPlace: String
    val fieldPlacePlaceholder: String
    val fieldAmount: String
    val fieldAmountPlaceholder: String
    val fieldGiftItem: String
    val fieldGiftItemPlaceholder: String
    val fieldEventName: String
    val fieldEventNamePlaceholder: String
    val savingProgress: String
    val saveEntry: String
    val lastFiveTitle: String
    fun viewAllCount(count: Int): String
    val emptyHomeEntriesHint: String
    val syncPendingBadge: String
    val syncedBadge: String

    // Diary List Screen
    val totalAmountLabel: String
    val entriesLabel: String
    fun pendingEntriesBanner(count: Int): String
    val syncingShort: String
    val syncNow: String
    val searchHint: String
    val searchContentDesc: String
    val clearSearchContentDesc: String
    val exportPdf: String
    val exportCsv: String
    val emptyDiaryMessage: String
    fun noSearchMatch(query: String): String
    fun serialLabel(serial: Int): String
    fun placeLine(place: String): String
    fun giftLine(gift: String): String
    fun eventLine(event: String): String
    fun addedByLine(addedBy: String): String

    // Settings Screen
    val settingsTitle: String
    val googleDriveCardTitle: String
    val googleDriveCardDesc: String
    fun activeDiaryLabel(name: String): String
    val hostBadge: String
    val memberBadge: String
    val noDiaryConnectedHint: String
    val disconnectDiaryButton: String
    val familyTitleSectionTitle: String
    val familyTitleSectionDesc: String
    val familyTitleInputLabel: String
    val familyTitleInputPlaceholder: String
    val saveTitleButton: String
    val editorSectionDesc: String
    val saveNameButton: String
    val syncAndBackupTitle: String
    val syncAndBackupDesc: String
    fun syncButtonLabel(count: Int): String
    val refreshButtonLabel: String
    val themeCardTitle: String
    val themeDarkActive: String
    val themeLightActive: String
    val appTagline: String
    val accountSettingTitle: String
    val accountSettingSubtitle: String
    val restoreFromDriveButton: String
    val restoringFromDrive: String
    val restoreDialogTitle: String
    val restoreDialogDesc: String
    fun restoreLastUpdated(dateStr: String): String
    fun msgRestoredDiarySuccess(name: String, count: Int): String
    val msgNoDriveBackupsFound: String

    // Create Diary Dialog
    val createDiaryTitle: String
    val createDiarySubtitle: String
    val diaryNameLabel: String
    val diaryNamePlaceholder: String
    val createDiaryConfirm: String
    val creatingDiaryProgress: String

    // Share Diary Screen (QR + PIN)
    val backLabel: String
    val shareDiaryTitle: String
    val shareDiarySubtitle: String
    val enablingDriveShare: String
    val sharePinLabel: String
    val sharePinHelp: String
    val regeneratePinQr: String
    val copyInviteCode: String
    val shareViaApps: String
    fun shareInviteMessage(diaryName: String, inviteCode: String): String
    val noDiaryToShareTitle: String
    val noDiaryToShareDesc: String
    val retryButton: String

    // Join Shared Diary Screen (QR Scanner + PIN + Handshake)
    val joinDiaryTitle: String
    val joinDiarySubtitle: String
    val scanQrTab: String
    val pasteCodeTab: String
    val cameraPermissionTitle: String
    val cameraPermissionDesc: String
    val grantCameraPermission: String
    val pointCameraAtQr: String
    val qrScannedBadge: String
    val scanAgainButton: String
    val inviteCodeInputLabel: String
    val inviteCodeInputPlaceholder: String
    val enter4DigitPinLabel: String
    val enter4DigitPinPlaceholder: String
    val decryptAndOpenDrive: String
    val invalidPinOrQrError: String
    val signInBeforeJoiningError: String
    val driveHandshakeTitle: String
    val driveHandshakeDesc: String
    val reopenDriveTab: String
    val authorizeAndSyncButton: String
    val verifyingDriveAccess: String
    val resetJoinCode: String

    // Dialogs
    val deleteConfirmContentDesc: String
    val deleteEntryTitle: String
    fun deleteEntryConfirmMessage(naam: String, formattedAmount: String): String
    val yesDeleteButton: String
    val editEntryTitle: String
    val processingText: String
    val updateButton: String
    val deleteButton: String
    val closeButton: String
    val cancelButton: String

    // Snackbar / ViewModel Messages
    val msgEnterEditorName: String
    fun msgEditorUpdated(name: String): String
    val msgFamilyTitleRemoved: String
    fun msgFamilyTitleSaved(title: String): String
    val msgGoogleSignInSuccess: String
    val msgGoogleSignInCancelled: String
    val msgSignedOut: String
    val msgDriveAuthorized: String
    fun msgDiaryCreated(name: String): String
    fun msgJoinedDiarySuccess(name: String): String
    val msgDiaryDisconnected: String
    val msgInviteCodeCopied: String
    val msgExtractionError: String
    val msgEnterNameError: String
    val msgEnterPlaceError: String
    val msgEnterValidAmountError: String
    fun msgSavedSynced(naam: String, amount: Int): String
    fun msgSavedOffline(naam: String, amount: Int): String
    fun msgSyncedCount(count: Int): String
    val msgSyncUpToDate: String
    val msgEnterValidEditFields: String
    val msgEntryUpdated: String
    val msgEntryDeleted: String
    val msgFileOpenError: String
    val msgCsvReadyToShare: String
    fun msgCsvFailed(err: String): String
    val msgPdfSaved: String
    fun msgPdfFailed(err: String): String
    val msgLanguageChanged: String
    val msgDriveOpenNeeded: String

    // Repository & API errors
    val errNoInternet: String
    val errSignInRequired: String
    val errDriveUnauthorized: String
    val errSharePermissionFailed: String
    val defaultSharedDiaryName: String

    // Speech & Parser notices
    val errSpeechUnavailable: String
    val errSpeechNoMatch: String
    val errSpeechTimeout: String
    val errSpeechAudio: String
    val errSpeechNetwork: String
    val errSpeechPermission: String
    val errSpeechGeneric: String
    val errNoSpeechCaptured: String
    val speechParserNotice: String

    // Export (CSV & PDF)
    val csvHeader: String
    val csvStatusSynced: String
    val csvStatusPending: String
    fun csvTotalLine(count: Int, total: Long): String

    // OAuth / API Console Registration Help
    val oauthSetupTitle: String
    val oauthSetupDesc: String
    val oauthPackageLabel: String
    val oauthSha1Label: String
    val oauthCopyButton: String
    val oauthCopiedMsg: String
    val oauthSetupSteps: String
    fun pdfTitle(familyTitle: String): String
    fun pdfExportDateLine(dateStr: String): String
    fun pdfSummaryLine(count: Int, formattedTotal: String): String
    fun pdfContinuationHeader(pageNumber: Int): String
    val pdfTableHeaders: List<String>
    fun pdfPageFooter(pageNumber: Int): String
}

object HindiStrings : AppStrings {
    override val language = AppLanguage.HINDI
    override val appName = "Nevta Diary"

    override val chooseLanguageTitle = "ऐप की भाषा चुनें / Choose Language"
    override val chooseLanguageSubtitle = "आप अपनी सुविधा के अनुसार हिन्दी या English में आगे बढ़ सकते हैं"
    override val appLanguageCardTitle = "ऐप की भाषा (App Language)"
    override val appLanguageCardDesc = "पूरे ऐप की भाषा हिन्दी या English में बदलें।"

    override val navHome = "नेवता लिखें"
    override val navList = "पूरी डायरी"
    override val navSettings = "सेटिंग्स"

    override val onboardingTitle = "Nevta Diary में स्वागत है"
    override val onboardingSubtitle = "प्रथम सेटअप: भाषा, अपना नाम और परिवार/कार्यक्रम का नाम दर्ज करें। चाहें तो Google Drive सिंक अभी जोड़ें।"
    override val editorNameLabel = "संपादक का नाम"
    override val editorNamePlaceholder = "जैसे: राकेश कुमार"
    override val familyTitleOptionalLabel = "परिवार / आयोजन का नाम (वैकल्पिक)"
    override val familyTitlePlaceholder = "जैसे: शर्मा परिवार"
    override val googleDriveOptionalTitle = "Google Drive सिंक (वैकल्पिक)"
    override val googleDriveOptionalDesc = "अपने Google खाते से साइन-इन करें ताकि डेटा आपके अपने Drive में सुरक्षित रहे और परिवार से QR द्वारा साझा हो सके।"
    override val continueButton = "आगे बढ़ें"
    override val errEnterEditorName = "कृपया संपादक का नाम लिखें"

    override val welcomeMessage = "Nevta Diary में आपका हार्दिक स्वागत है"
    override val tapToContinue = "जारी रखने के लिए कहीं भी टैप करें"
    override fun greetUser(editorName: String) = "$editorName जी"
    override fun timeGreeting(hourOfDay: Int): String = when (hourOfDay) {
        in 5..11 -> "सुप्रभात"
        in 12..15 -> "शुभ दोपहर"
        in 16..20 -> "शुभ संध्या"
        else -> "शुभ रात्रि"
    }

    override val signInWithGoogle = "Google से साइन-इन करें"
    override val signingIn = "साइन-इन हो रहा है..."
    override val signOut = "साइन आउट"
    override fun signedInAccountLine(name: String, email: String) = "$name ($email)"
    override val notSignedInLabel = "Google खाता जुड़ा नहीं है"
    override val syncStatusSyncedToDrive = "Drive से सिंक"
    override val syncStatusSyncing = "सिंक हो रहा है..."
    override fun syncStatusOfflinePending(count: Int) = "ऑफलाइन - $count बाकी"
    override fun syncStatusOnlinePending(count: Int) = "सिंक बाकी ($count)"
    override val syncStatusLocalOnly = "फ़ोन में सहेजा (Local)"
    override val syncStatusOffline = "ऑफलाइन"
    override val refreshSyncContentDesc = "Drive से सिंक / ताज़ा करें"
    override val shareQrPinShort = "शेयर (QR + PIN)"
    override val joinDiaryShort = "डायरी जुड़ें"
    override val createNewDiaryButton = "नई डायरी बनाएं"

    override fun editorByline(name: String) = "संपादक: $name"
    override val offlineBanner = "इंटरनेट नहीं है — प्रविष्टि फोन में सहेजी जाएगी और नेटवर्क आने पर अपने-आप Drive से सिंक होगी।"
    override val micPermissionDenied = "बोलकर नेवता लिखने के लिए माइक की अनुमति दें, या नीचे सीधे टाइप करें।"
    override val micStopContentDesc = "बोलना बंद करें"
    override val micStartContentDesc = "बोलकर नेवता दर्ज करें"
    override val micListening = "सुन रहे हैं… कृपया बोलें"
    override val micInstruction = "बोलने के लिए माइक दबाएं\nउदाहरण: \"रमेश यादव, हाजीपुर, 501\""
    override val extractingDetails = "विवरण निकाला जा रहा है..."
    override fun heardPrefix(spoken: String) = "सुना गया: \"$spoken\""
    override val nevtaDetailsHeader = "नेवता विवरण"
    override val clearFormContentDesc = "फ़ॉर्म साफ़ करें"
    override val fieldName = "नाम"
    override val fieldNamePlaceholder = "जैसे: रमेश यादव"
    override val fieldPlace = "पता / गाँव"
    override val fieldPlacePlaceholder = "जैसे: हाजीपुर"
    override val fieldAmount = "रकम (₹)"
    override val fieldAmountPlaceholder = "जैसे: 501"
    override val fieldGiftItem = "उपहार / भेंट (वैकल्पिक)"
    override val fieldGiftItemPlaceholder = "जैसे: साड़ी, मिठाई, चाँदी का सिक्का"
    override val fieldEventName = "कार्यक्रम / अवसर (वैकल्पिक)"
    override val fieldEventNamePlaceholder = "जैसे: शुभ विवाह / तिलक"
    override val savingProgress = "सहेजा जा रहा है..."
    override val saveEntry = "सहेजें"
    override val lastFiveTitle = "अंतिम 5 प्रविष्टियाँ"
    override fun viewAllCount(count: Int) = "सभी देखें ($count)"
    override val emptyHomeEntriesHint = "अभी कोई प्रविष्टि नहीं है — ऊपर से पहली नेवता जोड़ें"
    override val syncPendingBadge = "सिंक बाकी"
    override val syncedBadge = "सिंक"

    override val totalAmountLabel = "कुल नेवता राशि"
    override val entriesLabel = "प्रविष्टियाँ"
    override fun pendingEntriesBanner(count: Int) = "$count प्रविष्टियाँ सिंक बाकी हैं"
    override val syncingShort = "सिंक..."
    override val syncNow = "सिंक करें"
    override val searchHint = "नाम, पता, उपहार या कार्यक्रम से खोजें…"
    override val searchContentDesc = "खोजें"
    override val clearSearchContentDesc = "खोज साफ़ करें"
    override val exportPdf = "PDF डाउनलोड"
    override val exportCsv = "Excel / CSV निर्यात"
    override val emptyDiaryMessage = "डायरी अभी खाली है।\nनीचे 'नेवता लिखें' टैब से पहली प्रविष्टि जोड़ें या ऊपर से खींचकर रिफ्रेश करें।"
    override fun noSearchMatch(query: String) = "\"$query\" के लिए कोई प्रविष्टि नहीं मिली।"
    override fun serialLabel(serial: Int) = "क्रम #$serial"
    override fun placeLine(place: String) = "पता: ${place.ifBlank { "-" }}"
    override fun giftLine(gift: String) = "उपहार: $gift"
    override fun eventLine(event: String) = "अवसर: $event"
    override fun addedByLine(addedBy: String) = "किसने जोड़ा: ${addedBy.ifBlank { "-" }}"

    override val settingsTitle = "सेटिंग्स"
    override val googleDriveCardTitle = "Google Drive और परिवार साझाकरण"
    override val googleDriveCardDesc = "डायरी आपके अपने Google Drive में सुरक्षित रहती है। परिवार के सदस्य QR कोड और 4-अंकीय PIN से जुड़ सकते हैं।"
    override fun activeDiaryLabel(name: String) = "सक्रिय डायरी: $name"
    override val hostBadge = "होस्ट"
    override val memberBadge = "सदस्य"
    override val noDiaryConnectedHint = "अभी कोई Google Drive डायरी जुड़ी नहीं है। नई डायरी बनाएं या QR/कोड से परिवार की डायरी में जुड़ें।"
    override val disconnectDiaryButton = "डायरी डिस्कनेक्ट करें"
    override val familyTitleSectionTitle = "परिवार / आयोजन का नाम"
    override val familyTitleSectionDesc = "यहाँ अपने परिवार या आयोजन का शीर्षक लिखें — यह पूरे ऐप, डिफ़ॉल्ट अवसर और PDF में दिखाई देगा।"
    override val familyTitleInputLabel = "परिवार / आयोजन शीर्षक"
    override val familyTitleInputPlaceholder = "जैसे: शर्मा परिवार / शुभ विवाह"
    override val saveTitleButton = "शीर्षक सहेजें"
    override val editorSectionDesc = "डायरी में नई नेवता जोड़ने पर यही नाम 'किसने जोड़ा' के रूप में दर्ज होगा।"
    override val saveNameButton = "नाम सहेजें"
    override val syncAndBackupTitle = "सिंक और बैकअप"
    override val syncAndBackupDesc = "ऑफलाइन सहेजी गई प्रविष्टियाँ इंटरनेट आने पर बिना किसी डेटा नुकसान के स्वतः Drive में मर्ज हो जाती हैं।"
    override fun syncButtonLabel(count: Int) = if (count > 0) "सिंक ($count)" else "Drive सिंक"
    override val refreshButtonLabel = "ताज़ा करें"
    override val themeCardTitle = "डार्क / लाइट थीम"
    override val themeDarkActive = "अभी डार्क मोड सक्रिय है (फ़ोन सेटिंग के अनुसार स्वतः)"
    override val themeLightActive = "अभी लाइट मोड सक्रिय है (फ़ोन सेटिंग के अनुसार स्वतः)"
    override val appTagline = "बिहार के शुभ अवसरों की पारंपरिक शगुन पुस्तिका"

    override val createDiaryTitle = "नई Google Drive डायरी बनाएं"
    override val createDiarySubtitle = "आपके Google Drive में एक सुरक्षित JSON डायरी फ़ाइल बनेगी जिसे आप QR व PIN से परिवार के साथ साझा कर सकेंगे।"
    override val diaryNameLabel = "डायरी का नाम"
    override val diaryNamePlaceholder = "जैसे: शर्मा परिवार विवाह 2026"
    override val createDiaryConfirm = "डायरी बनाएं"
    override val creatingDiaryProgress = "Drive पर डायरी बनाई जा रही है..."

    override val backLabel = "वापस जाएं"
    override val shareDiaryTitle = "डायरी साझा करें (QR + PIN)"
    override val shareDiarySubtitle = "यह QR कोड एन्क्रिप्टेड है — कोई भी Drive लिंक दिखाई नहीं देता। परिवार के सदस्य को QR स्कैन कराएं या कोड व 4-अंकीय PIN भेजें।"
    override val enablingDriveShare = "Google Drive साझा अनुमति सेट की जा रही है..."
    override val sharePinLabel = "4-अंकीय सुरक्षा PIN"
    override val sharePinHelp = "रिश्तेदार/सदस्य को डायरी खोलने के लिए यही PIN डालना होगा"
    override val regeneratePinQr = "नया PIN व QR बनाएं"
    override val copyInviteCode = "इनवाइट कोड कॉपी करें"
    override val shareViaApps = "WhatsApp / अन्य से भेजें"
    override fun shareInviteMessage(diaryName: String, inviteCode: String) =
        "Nevta Diary (${diaryName.ifBlank { "Family Ledger" }}) में जुड़ने के लिए यह एन्क्रिप्टेड इनवाइट कोड पेस्ट करें और मुझसे 4-अंकीय PIN पूछें:\n\n$inviteCode"
    override val noDiaryToShareTitle = "साझा करने के लिए कोई Drive डायरी नहीं है"
    override val noDiaryToShareDesc = "पहले अपने Google खाते से साइन-इन करके 'नई डायरी बनाएं' पर टैप करें।"
    override val retryButton = "पुनः प्रयास करें"

    override val joinDiaryTitle = "साझा डायरी से जुड़ें"
    override val joinDiarySubtitle = "परिवार का QR कोड स्कैन करें या WhatsApp से मिला NEVTA1:... कोड पेस्ट करें और 4-अंकीय PIN दर्ज करें।"
    override val scanQrTab = "QR स्कैन करें"
    override val pasteCodeTab = "कोड पेस्ट करें"
    override val cameraPermissionTitle = "QR स्कैन के लिए कैमरा अनुमति चाहिए"
    override val cameraPermissionDesc = "कृपया कैमरा अनुमति दें, या ऊपर 'कोड पेस्ट करें' चुनें।"
    override val grantCameraPermission = "कैमरा अनुमति दें"
    override val pointCameraAtQr = "कैमरे को परिवार के QR कोड के सामने रखें"
    override val qrScannedBadge = "QR कोड स्कैन हो गया!"
    override val scanAgainButton = "फिर से स्कैन करें"
    override val inviteCodeInputLabel = "एन्क्रिप्टेड इनवाइट कोड (NEVTA1:...)"
    override val inviteCodeInputPlaceholder = "NEVTA1:..."
    override val enter4DigitPinLabel = "4-अंकीय PIN दर्ज करें"
    override val enter4DigitPinPlaceholder = "जैसे: 4829"
    override val decryptAndOpenDrive = "डायरी से जुड़ें और सिंक करें"
    override val invalidPinOrQrError = "अमान्य PIN या QR कोड (Invalid PIN or QR Code)"
    override val signInBeforeJoiningError = "साझा डायरी से जुड़ने के लिए पहले Google से साइन-इन करें।"
    override val driveHandshakeTitle = "Google Drive अनुमति पूर्ण करें"
    override val driveHandshakeDesc = "यदि साझा डायरी सीधे न खुले, तो नीचे 'Drive टैब फिर से खोलें' दबाएं या होस्ट से एक बार फिर 'Share (QR + PIN)' खोलने को कहें।"
    override val reopenDriveTab = "Drive टैब फिर से खोलें"
    override val authorizeAndSyncButton = "Authorize & Sync"
    override val verifyingDriveAccess = "डायरी जोड़ी और सिंक की जा रही है..."
    override val resetJoinCode = "दूसरा कोड / QR उपयोग करें"

    override val deleteConfirmContentDesc = "हटाने की पुष्टि"
    override val deleteEntryTitle = "प्रविष्टि हटाएं?"
    override fun deleteEntryConfirmMessage(naam: String, formattedAmount: String) =
        "क्या आप वाकई \"$naam\" ($formattedAmount) की नेवता प्रविष्टि हटाना चाहते हैं?"
    override val yesDeleteButton = "हाँ, हटाएं"
    override val editEntryTitle = "प्रविष्टि संपादित करें"
    override val processingText = "प्रक्रिया जारी है..."
    override val updateButton = "अपडेट करें"
    override val deleteButton = "हटाएं"
    override val closeButton = "बंद करें"
    override val cancelButton = "रद्द करें"

    override val msgEnterEditorName = "कृपया संपादक का नाम लिखें"
    override fun msgEditorUpdated(name: String) = "संपादक का नाम अपडेट हो गया: $name"
    override val msgFamilyTitleRemoved = "परिवार का शीर्षक हटाया गया"
    override fun msgFamilyTitleSaved(title: String) = "परिवार का शीर्षक सहेजा गया: $title"
    override val msgGoogleSignInSuccess = "Google से सफलतापूर्वक साइन-इन हो गया!"
    override val msgGoogleSignInCancelled = "Google साइन-इन रद्द किया गया"
    override val msgSignedOut = "Google खाते से साइन आउट हो गया"
    override val msgDriveAuthorized = "Google Drive अनुमति मिल गई!"
    override fun msgDiaryCreated(name: String) = "\"$name\" Google Drive में सफलतापूर्वक बन गई!"
    override fun msgJoinedDiarySuccess(name: String) = "\"$name\" डायरी जुड़ गई और सिंक हो गई!"
    override val msgDiaryDisconnected = "Drive डायरी डिस्कनेक्ट की गई"
    override val msgInviteCodeCopied = "इनवाइट कोड कॉपी हो गया!"
    override val msgExtractionError = "विवरण निकालने में समस्या हुई"
    override val msgEnterNameError = "कृपया नाम दर्ज करें"
    override val msgEnterPlaceError = "कृपया पता / गाँव दर्ज करें"
    override val msgEnterValidAmountError = "कृपया सही रकम (संख्या में) दर्ज करें"
    override fun msgSavedSynced(naam: String, amount: Int) = "सहेजा गया और Drive से सिंक हुआ! ($naam - ₹$amount)"
    override fun msgSavedOffline(naam: String, amount: Int) = "फ़ोन में सहेजा गया (सिंक बाकी): $naam - ₹$amount"
    override fun msgSyncedCount(count: Int) = "$count प्रविष्टियाँ Drive के साथ सिंक हो गईं!"
    override val msgSyncUpToDate = "डायरी पहले से Drive के साथ अप-टू-डेट है"
    override val msgEnterValidEditFields = "कृपया नाम, पता और सही रकम दर्ज करें"
    override val msgEntryUpdated = "प्रविष्टि अपडेट हो गई!"
    override val msgEntryDeleted = "प्रविष्टि हटा दी गई"
    override val msgFileOpenError = "फ़ाइल खोली नहीं जा सकी"
    override val msgCsvReadyToShare = "Excel / CSV फ़ाइल तैयार है!"
    override fun msgCsvFailed(err: String) = "CSV निर्यात विफल रहा: $err"
    override val msgPdfSaved = "PDF फ़ाइल सफलतापूर्वक सहेजी गई!"
    override fun msgPdfFailed(err: String) = "PDF निर्यात विफल रहा: $err"
    override val msgLanguageChanged = "ऐप की भाषा हिन्दी कर दी गई है"
    override val msgDriveOpenNeeded = "साझा डायरी अभी खुल नहीं सकी। कृपया होस्ट से एक बार 'Share (QR + PIN)' खोलने को कहें और फिर 'Authorize & Sync' दबाएं।"

    override val errNoInternet = "इंटरनेट उपलब्ध नहीं है"
    override val errSignInRequired = "कृपया पहले Google से साइन-इन करें"
    override val errDriveUnauthorized = "Google Drive सत्र समाप्त हो गया — कृपया पुनः अनुमति दें"
    override val errSharePermissionFailed = "Google Drive साझा अनुमति नहीं मिल सकी"
    override val defaultSharedDiaryName = "साझा नेवता डायरी"

    override val errSpeechUnavailable = "इस डिवाइस पर वॉइस सेवा उपलब्ध नहीं है। कृपया विवरण टाइप करें।"
    override val errSpeechNoMatch = "आवाज़ समझ नहीं आई, कृपया फिर से बोलें।"
    override val errSpeechTimeout = "कोई आवाज़ सुनाई नहीं दी।"
    override val errSpeechAudio = "माइक्रोफ़ोन में समस्या आई।"
    override val errSpeechNetwork = "वॉइस पहचान के लिए इंटरनेट आवश्यक है, या कृपया टाइप करें।"
    override val errSpeechPermission = "माइक की अनुमति आवश्यक है।"
    override val errSpeechGeneric = "बोलने में त्रुटि हुई, कृपया पुनः प्रयास करें।"
    override val errNoSpeechCaptured = "कोई आवाज़ प्राप्त नहीं हुई।"
    override val speechParserNotice = "सुने गए शब्दों से ऑन-डिवाइस पार्सिंग द्वारा विवरण भरा गया है — कृपया सहेजने से पहले जांच लें।"

    override val csvHeader = "क्रम,नाम,पता,रकम (₹),उपहार,अवसर,किसने जोड़ा,समय,स्थिति"
    override val csvStatusSynced = "Drive सिंक"
    override val csvStatusPending = "सिंक बाकी"
    fun csvTotalLineHelper(count: Int, total: Long) = ",कुल प्रविष्टियाँ: $count,कुल रकम,$total,,,,,"
    override fun csvTotalLine(count: Int, total: Long) = csvTotalLineHelper(count, total)
    override fun pdfTitle(familyTitle: String) = if (familyTitle.isNotBlank()) {
        "Nevta Diary — ${familyTitle.trim()}"
    } else {
        "Nevta Diary — अभिलेख"
    }
    override fun pdfExportDateLine(dateStr: String) = "निर्यात दिनांक: $dateStr"
    override fun pdfSummaryLine(count: Int, formattedTotal: String) =
        "कुल प्रविष्टियाँ: $count     |     कुल नेवता राशि: $formattedTotal"
    override fun pdfContinuationHeader(pageNumber: Int) = "Nevta Diary — पृष्ठ $pageNumber"
    override val pdfTableHeaders = listOf("क्रम", "नाम / उपहार", "पता / अवसर", "रकम (₹)", "किसने जोड़ा")
    override fun pdfPageFooter(pageNumber: Int) = "पृष्ठ $pageNumber"

    override val oauthSetupTitle = "Google Cloud OAuth सेटअप आवश्यक है"
    override val oauthSetupDesc = "Google Play Services ने इस APK के पैकेज नाम और SHA-1 को आपके Google Cloud प्रोजेक्ट में पंजीकृत नहीं पाया (UNREGISTERED_ON_API_CONSOLE)।"
    override val oauthPackageLabel = "पैकेज नाम (Package Name)"
    override val oauthSha1Label = "इस ऐप का SHA-1 फ़िंगरप्रिंट"
    override val oauthCopyButton = "कॉपी"
    override val oauthCopiedMsg = "क्लिपबोर्ड में कॉपी हो गया!"
    override val oauthSetupSteps = "1. Google Cloud Console → APIs & Services → Credentials खोलें।\n2. Create Credentials → OAuth client ID → Android चुनें।\n3. ऊपर दिया पैकेज नाम और SHA-1 जोड़ें और Create दबाएँ।"
    override val accountSettingTitle = "अकाउंट सेटिंग (Account Setting)"
    override val accountSettingSubtitle = "Google Drive साइन-इन और फ़ैमिली शेयरिंग"
    override val restoreFromDriveButton = "Drive से रीस्टोर करें"
    override val restoringFromDrive = "डायरी खोजी जा रही है…"
    override val restoreDialogTitle = "डायरी रीस्टोर करें"
    override val restoreDialogDesc = "आपके Google Drive में मिली पिछली डायरियों में से चुनें:"
    override fun restoreLastUpdated(dateStr: String) = "अंतिम अपडेट: $dateStr"
    override fun msgRestoredDiarySuccess(name: String, count: Int) =
        "\"$name\" रीस्टोर हो गई ($count प्रविष्टियाँ वापस आ गईं)!"
    override val msgNoDriveBackupsFound = "इस Google खाते की Drive में कोई पिछली डायरी नहीं मिली"
}

object EnglishStrings : AppStrings {
    override val language = AppLanguage.ENGLISH
    override val appName = "Nevta Diary"

    override val chooseLanguageTitle = "Choose App Language / भाषा चुनें"
    override val chooseLanguageSubtitle = "Members can continue in English or हिन्दी anytime"
    override val appLanguageCardTitle = "App Language (ऐप की भाषा)"
    override val appLanguageCardDesc = "Switch the entire app between English and हिन्दी."

    override val navHome = "Add Nevta"
    override val navList = "Full Diary"
    override val navSettings = "Settings"

    override val onboardingTitle = "Welcome to Nevta Diary"
    override val onboardingSubtitle = "First-time setup: choose language, enter your name and family/event title. Optionally connect Google Drive now."
    override val editorNameLabel = "Editor Name"
    override val editorNamePlaceholder = "e.g. Rakesh Kumar"
    override val familyTitleOptionalLabel = "Family / Event Title (Optional)"
    override val familyTitlePlaceholder = "e.g. Sharma Family"
    override val googleDriveOptionalTitle = "Google Drive Sync (Optional)"
    override val googleDriveOptionalDesc = "Sign in with Google to store your family ledger in your own Drive and share via QR + 4-digit PIN."
    override val continueButton = "Continue"
    override val errEnterEditorName = "Please enter the editor name"

    override val welcomeMessage = "Warm welcome to Nevta Diary"
    override val tapToContinue = "Tap anywhere to continue"
    override fun greetUser(editorName: String) = "$editorName Ji"
    override fun timeGreeting(hourOfDay: Int): String = when (hourOfDay) {
        in 5..11 -> "Good Morning (सुप्रभात)"
        in 12..15 -> "Good Afternoon (शुभ दोपहर)"
        in 16..20 -> "Good Evening (शुभ संध्या)"
        else -> "Good Night (शुभ रात्रि)"
    }

    override val signInWithGoogle = "Sign in with Google"
    override val signingIn = "Signing in..."
    override val signOut = "Sign Out"
    override fun signedInAccountLine(name: String, email: String) = "$name ($email)"
    override val notSignedInLabel = "Google account not connected"
    override val syncStatusSyncedToDrive = "Synced to Drive"
    override val syncStatusSyncing = "Syncing..."
    override fun syncStatusOfflinePending(count: Int) = "Offline - $count pending"
    override fun syncStatusOnlinePending(count: Int) = "$count pending sync"
    override val syncStatusLocalOnly = "Local only"
    override val syncStatusOffline = "Offline"
    override val refreshSyncContentDesc = "Sync / refresh with Drive"
    override val shareQrPinShort = "Share (QR + PIN)"
    override val joinDiaryShort = "Join Diary"
    override val createNewDiaryButton = "Create New Diary"

    override fun editorByline(name: String) = "Editor: $name"
    override val offlineBanner = "No internet — entry is saved locally and will automatically merge with Google Drive when online."
    override val micPermissionDenied = "Allow microphone permission to speak entries, or type directly below."
    override val micStopContentDesc = "Stop listening"
    override val micStartContentDesc = "Speak to add Nevta"
    override val micListening = "Listening… please speak"
    override val micInstruction = "Tap the mic to speak\nExample: \"Ramesh Yadav, Hajipur, 501\""
    override val extractingDetails = "Extracting details..."
    override fun heardPrefix(spoken: String) = "Heard: \"$spoken\""
    override val nevtaDetailsHeader = "Nevta Details"
    override val clearFormContentDesc = "Clear form"
    override val fieldName = "Guest Name"
    override val fieldNamePlaceholder = "e.g. Ramesh Yadav"
    override val fieldPlace = "Village / Address"
    override val fieldPlacePlaceholder = "e.g. Hajipur"
    override val fieldAmount = "Amount (₹)"
    override val fieldAmountPlaceholder = "e.g. 501"
    override val fieldGiftItem = "Gift Item (Optional)"
    override val fieldGiftItemPlaceholder = "e.g. Sweets, Saree, Silver Coin"
    override val fieldEventName = "Event Name (Optional)"
    override val fieldEventNamePlaceholder = "e.g. Wedding / Tilak"
    override val savingProgress = "Saving..."
    override val saveEntry = "Save"
    override val lastFiveTitle = "Last 5 Entries"
    override fun viewAllCount(count: Int) = "View All ($count)"
    override val emptyHomeEntriesHint = "No entries yet — add your first Nevta above"
    override val syncPendingBadge = "Pending"
    override val syncedBadge = "Synced"

    override val totalAmountLabel = "Total Nevta Amount"
    override val entriesLabel = "Entries"
    override fun pendingEntriesBanner(count: Int) = "$count entries pending Drive sync"
    override val syncingShort = "Syncing..."
    override val syncNow = "Sync Now"
    override val searchHint = "Search by name, village, gift, or event…"
    override val searchContentDesc = "Search"
    override val clearSearchContentDesc = "Clear search"
    override val exportPdf = "Download PDF"
    override val exportCsv = "Export as Excel / CSV"
    override val emptyDiaryMessage = "The diary is empty.\nAdd your first entry from 'Add Nevta' or pull down to sync with Google Drive."
    override fun noSearchMatch(query: String) = "No entries found for \"$query\"."
    override fun serialLabel(serial: Int) = "No. #$serial"
    override fun placeLine(place: String) = "Place: ${place.ifBlank { "-" }}"
    override fun giftLine(gift: String) = "Gift: $gift"
    override fun eventLine(event: String) = "Event: $event"
    override fun addedByLine(addedBy: String) = "Added by: ${addedBy.ifBlank { "-" }}"

    override val settingsTitle = "Settings"
    override val googleDriveCardTitle = "Google Drive & Family Sharing"
    override val googleDriveCardDesc = "Your ledger lives inside your own Google Drive. Family members join via encrypted QR code + 4-digit PIN."
    override fun activeDiaryLabel(name: String) = "Active Diary: $name"
    override val hostBadge = "Host"
    override val memberBadge = "Member"
    override val noDiaryConnectedHint = "No Google Drive diary connected yet. Create a new diary or join a family diary using QR/invite code."
    override val disconnectDiaryButton = "Disconnect Diary"
    override val familyTitleSectionTitle = "Family / Event Title"
    override val familyTitleSectionDesc = "Enter your family or event title — used across the app, default event label, and PDF exports."
    override val familyTitleInputLabel = "Family / Event Title"
    override val familyTitleInputPlaceholder = "e.g. Sharma Family / Wedding"
    override val saveTitleButton = "Save Title"
    override val editorSectionDesc = "Recorded under 'Added by' whenever you save a new Nevta entry."
    override val saveNameButton = "Save Name"
    override val syncAndBackupTitle = "Sync & Backup"
    override val syncAndBackupDesc = "Entries saved offline are merged conflict-free by entry ID and latest timestamp when internet returns."
    override fun syncButtonLabel(count: Int) = if (count > 0) "Sync ($count)" else "Sync Drive"
    override val refreshButtonLabel = "Refresh"
    override val themeCardTitle = "Dark / Light Theme"
    override val themeDarkActive = "Dark mode active (follows system setting)"
    override val themeLightActive = "Light mode active (follows system setting)"
    override val appTagline = "Traditional digital ledger for auspicious wedding gifts"

    override val createDiaryTitle = "Create New Drive Diary"
    override val createDiarySubtitle = "Creates a private JSON ledger in your own Google Drive that you can share via encrypted QR + 4-digit PIN."
    override val diaryNameLabel = "Diary Name"
    override val diaryNamePlaceholder = "e.g. Sharma Wedding 2026"
    override val createDiaryConfirm = "Create Diary"
    override val creatingDiaryProgress = "Creating diary in Google Drive..."

    override val backLabel = "Back"
    override val shareDiaryTitle = "Share Diary (QR + PIN)"
    override val shareDiarySubtitle = "This QR code is AES-256 encrypted — no Drive links are ever shown. Share the QR or invite code and tell your relative the 4-digit PIN."
    override val enablingDriveShare = "Enabling secure Google Drive sharing permission..."
    override val sharePinLabel = "4-Digit Security PIN"
    override val sharePinHelp = "Your relative must enter this PIN to decrypt and join"
    override val regeneratePinQr = "Regenerate PIN & QR"
    override val copyInviteCode = "Copy Invite Code"
    override val shareViaApps = "Share via WhatsApp / Apps"
    override fun shareInviteMessage(diaryName: String, inviteCode: String) =
        "Paste this encrypted invite code in Nevta Diary (${diaryName.ifBlank { "Family Ledger" }}) and ask me for the 4-digit PIN:\n\n$inviteCode"
    override val noDiaryToShareTitle = "No Google Drive Diary Connected"
    override val noDiaryToShareDesc = "Sign in with Google and tap 'Create New Diary' first before sharing."
    override val retryButton = "Retry"

    override val joinDiaryTitle = "Join Shared Diary"
    override val joinDiarySubtitle = "Scan the host's QR code or paste the NEVTA1:... invite code and enter the 4-digit PIN."
    override val scanQrTab = "Scan QR"
    override val pasteCodeTab = "Paste Code"
    override val cameraPermissionTitle = "Camera permission needed for QR scan"
    override val cameraPermissionDesc = "Grant camera access to scan the host's QR code, or switch to 'Paste Code'."
    override val grantCameraPermission = "Allow Camera"
    override val pointCameraAtQr = "Point the camera at the host's Nevta Diary QR code"
    override val qrScannedBadge = "QR Code Scanned!"
    override val scanAgainButton = "Scan Again"
    override val inviteCodeInputLabel = "Encrypted Invite Code (NEVTA1:...)"
    override val inviteCodeInputPlaceholder = "NEVTA1:..."
    override val enter4DigitPinLabel = "4-Digit PIN"
    override val enter4DigitPinPlaceholder = "e.g. 4829"
    override val decryptAndOpenDrive = "Join & Sync Diary"
    override val invalidPinOrQrError = "Invalid PIN or QR Code"
    override val signInBeforeJoiningError = "Please sign in with Google before joining a shared diary."
    override val driveHandshakeTitle = "Complete Drive Access"
    override val driveHandshakeDesc = "If the shared diary could not be reached automatically, ask the host to open Share (QR + PIN) once, then tap 'Authorize & Sync'."
    override val reopenDriveTab = "Reopen Drive Tab"
    override val authorizeAndSyncButton = "Authorize & Sync"
    override val verifyingDriveAccess = "Joining & syncing diary..."
    override val resetJoinCode = "Use a different QR / code"

    override val deleteConfirmContentDesc = "Delete confirmation"
    override val deleteEntryTitle = "Delete Entry?"
    override fun deleteEntryConfirmMessage(naam: String, formattedAmount: String) =
        "Are you sure you want to delete \"$naam\" ($formattedAmount)?"
    override val yesDeleteButton = "Yes, Delete"
    override val editEntryTitle = "Edit Entry"
    override val processingText = "Processing..."
    override val updateButton = "Update"
    override val deleteButton = "Delete"
    override val closeButton = "Close"
    override val cancelButton = "Cancel"

    override val msgEnterEditorName = "Please enter the editor name"
    override fun msgEditorUpdated(name: String) = "Editor name updated: $name"
    override val msgFamilyTitleRemoved = "Family title removed"
    override fun msgFamilyTitleSaved(title: String) = "Family title saved: $title"
    override val msgGoogleSignInSuccess = "Signed in with Google!"
    override val msgGoogleSignInCancelled = "Google sign-in cancelled"
    override val msgSignedOut = "Signed out of Google account"
    override val msgDriveAuthorized = "Google Drive access authorized!"
    override fun msgDiaryCreated(name: String) = "Diary \"$name\" created in your Google Drive!"
    override fun msgJoinedDiarySuccess(name: String) = "Joined \"$name\" and synced entries!"
    override val msgDiaryDisconnected = "Disconnected from Drive diary"
    override val msgInviteCodeCopied = "Invite code copied!"
    override val msgExtractionError = "Could not extract details from speech"
    override val msgEnterNameError = "Please enter guest name"
    override val msgEnterPlaceError = "Please enter village / address"
    override val msgEnterValidAmountError = "Please enter a valid numeric amount"
    override fun msgSavedSynced(naam: String, amount: Int) = "Saved & synced to Drive! ($naam - ₹$amount)"
    override fun msgSavedOffline(naam: String, amount: Int) = "Saved locally (pending sync): $naam - ₹$amount"
    override fun msgSyncedCount(count: Int) = "$count local changes merged & synced to Drive!"
    override val msgSyncUpToDate = "Ledger is synced and up to date with Drive"
    override val msgEnterValidEditFields = "Please enter valid name, village/address, and amount"
    override val msgEntryUpdated = "Entry updated!"
    override val msgEntryDeleted = "Entry deleted"
    override val msgFileOpenError = "Could not open file"
    override val msgCsvReadyToShare = "Excel / CSV file ready!"
    override fun msgCsvFailed(err: String) = "CSV export failed: $err"
    override val msgPdfSaved = "PDF file saved successfully!"
    override fun msgPdfFailed(err: String) = "PDF export failed: $err"
    override val msgLanguageChanged = "App language switched to English"
    override val msgDriveOpenNeeded = "Could not access the shared diary yet. Ask the host to open Share (QR + PIN) once, then tap 'Authorize & Sync'."

    override val errNoInternet = "No internet connection"
    override val errSignInRequired = "Please sign in with Google first"
    override val errDriveUnauthorized = "Google Drive authorization expired — please re-authorize"
    override val errSharePermissionFailed = "Could not enable Google Drive sharing permissions"
    override val defaultSharedDiaryName = "Shared Nevta Diary"

    override val errSpeechUnavailable = "Voice recognition is unavailable on this device. Please type details."
    override val errSpeechNoMatch = "Could not recognize speech, please try again."
    override val errSpeechTimeout = "No speech detected."
    override val errSpeechAudio = "Microphone audio error."
    override val errSpeechNetwork = "Internet required for voice recognition, or type manually."
    override val errSpeechPermission = "Microphone permission is required."
    override val errSpeechGeneric = "Voice input error, please try again."
    override val errNoSpeechCaptured = "No voice input captured."
    override val speechParserNotice = "Filled using on-device speech parsing — please verify details before saving."

    override val csvHeader = "Serial,Guest Name,Village/Address,Amount (INR),Gift Item,Event Name,Added By,Timestamp,Status"
    override val csvStatusSynced = "Synced"
    override val csvStatusPending = "Pending"
    override fun csvTotalLine(count: Int, total: Long) = ",Total Entries: $count,Total Amount,$total,,,,,"
    override fun pdfTitle(familyTitle: String) = if (familyTitle.isNotBlank()) {
        "Nevta Diary — ${familyTitle.trim()}"
    } else {
        "Nevta Diary — Ledger"
    }
    override fun pdfExportDateLine(dateStr: String) = "Exported: $dateStr"
    override fun pdfSummaryLine(count: Int, formattedTotal: String) =
        "Total Entries: $count     |     Total Amount: $formattedTotal"
    override fun pdfContinuationHeader(pageNumber: Int) = "Nevta Diary — Page $pageNumber"
    override val pdfTableHeaders = listOf("No.", "Guest / Gift", "Village / Event", "Amount (₹)", "Added By")
    override fun pdfPageFooter(pageNumber: Int) = "Page $pageNumber"

    override val oauthSetupTitle = "Google Cloud OAuth Setup Needed"
    override val oauthSetupDesc = "Google Play Services could not find an Android OAuth Client ID matching this APK's package name and signing SHA-1 (UNREGISTERED_ON_API_CONSOLE)."
    override val oauthPackageLabel = "Package Name"
    override val oauthSha1Label = "Installed APK SHA-1 Fingerprint"
    override val oauthCopyButton = "Copy"
    override val oauthCopiedMsg = "Copied to clipboard!"
    override val oauthSetupSteps = "1. Open Google Cloud Console → APIs & Services → Credentials.\n2. Click Create Credentials → OAuth client ID → Android.\n3. Paste the Package Name and SHA-1 above and click Create."
    override val accountSettingTitle = "Account Setting"
    override val accountSettingSubtitle = "Google Drive sign-in & family sharing"
    override val restoreFromDriveButton = "Restore from Drive"
    override val restoringFromDrive = "Checking Drive…"
    override val restoreDialogTitle = "Restore Diary"
    override val restoreDialogDesc = "Choose a previous diary backup found in your Google Drive:"
    override fun restoreLastUpdated(dateStr: String) = "Updated: $dateStr"
    override fun msgRestoredDiarySuccess(name: String, count: Int) =
        "Restored \"$name\" ($count entries recovered from Drive)!"
    override val msgNoDriveBackupsFound = "No previous Nevta Diary backups found in this Google Drive"
}
