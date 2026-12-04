package com.example.core.localization

enum class AppLanguage(val code: String, val label: String) {
    NEPALI("ne", "नेपाली"),
    ENGLISH("en", "English");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: NEPALI
    }
}

interface LocalizedStrings {
    val appName: String
    val tagline: String
    val continueWithGoogle: String
    val signingIn: String
    val privacyNoticeSummary: String
    val termsLabel: String
    val privacyLabel: String
    val close: String
    val back: String
    val next: String
    val publishProfile: String
    val saveChanges: String
    val cancel: String
    val confirm: String
    val retry: String
    // Bottom nav
    val navHome: String
    val navLikes: String
    val navExplore: String
    val navCulture: String
    val navProfile: String
    // Discovery
    val tabNearby: String
    val tabForYou: String
    val tabAllNepal: String
    val notInterested: String
    val interested: String
    val verifiedBadge: String
    val activeRequestBanner: String
    val emptyDiscoveryTitle: String
    val emptyDiscoveryBody: String
    val resetFilters: String
    val dismissedUndo: String
    val undo: String
    // Interest Sent
    val interestSentTitle: String
    val interestSentSubtitle: String
    val keepExploring: String
    val viewProfile: String
    val exploreMore: String
    // Likes / Connections
    val incomingTab: String
    val outgoingTab: String
    val chatsTab: String
    val approve: String
    val decline: String
    val withdraw: String
    val waitingApproval: String
    val emptyIncomingTitle: String
    val emptyIncomingBody: String
    val emptyOutgoingTitle: String
    val emptyOutgoingBody: String
    val emptyChatsTitle: String
    val emptyChatsBody: String
    val mutualConnectionTitle: String
    val mutualConnectionBody: String
    val sayHello: String
    // Chat
    val typeMessageHint: String
    val send: String
    val recordVoiceHint: String
    val recordingVoice: String
    val voicePreviewReady: String
    val micPermissionNeeded: String
    val chatMutedBadge: String
    val muteChat: String
    val unmuteChat: String
    val blockUser: String
    val reportUser: String
    val emptyMessages: String
    val deleteMessageLabel: String
    val deleteMessageConfirm: String
    // Onboarding & Custom Inputs
    val onboardingTitle: String
    val stepIdentity: String
    val stepGender: String
    val stepPhoto: String
    val stepAbout: String
    val stepInterests: String
    val stepLocation: String
    val stepPreferences: String
    val displayNameLabel: String
    val dobLabel: String
    val dobHint: String
    val dobModeAd: String
    val dobModeBs: String
    val dobBsLabel: String
    val dobBsHint: String
    val age18Error: String
    val genderLabel: String
    val genderMale: String
    val genderFemale: String
    val genderEligibilityNote: String
    val selectPhoto: String
    val browseFoldersPhoto: String
    val takePhoto: String
    val photoRequiredNote: String
    val bioLabel: String
    val lookingForLabel: String
    val promptsLabel: String
    val customPromptQuestionLabel: String
    val customPromptAnswerLabel: String
    val addCustomPrompt: String
    val customInterestLabel: String
    val addCustomInterest: String
    val culturalBadgeLabel: String
    val provinceLabel: String
    val districtLabel: String
    val municipalityLabel: String
    val detectCity: String
    val locationPrivacyNote: String
    val acceptTermsCheckbox: String
    // Moments & Saved Notes (Center Lotus Hub)
    val momentsTitle: String
    val momentsFeedTab: String
    val savedNotesTab: String
    val todosTab: String
    val shareThoughtCta: String
    val thoughtPlaceholder: String
    val savePostNote: String
    val addPersonalNote: String
    val addTodoCta: String
    val noteSavedToast: String
    val postPublishedToast: String
    val emptyMomentsTitle: String
    val emptyMomentsBody: String
    val emptyNotesTitle: String
    val emptyNotesBody: String
    val emptyTodosTitle: String
    val emptyTodosBody: String
    val icebreakerButton: String
    // Culture & Maps Grounding
    val cultureTitle: String
    val festivalsSection: String
    val festivalCountdownTitle: String
    val heritageSection: String
    val dateSpotsTitle: String
    val dateSpotsSubtitle: String
    val searchPlacesHint: String
    val findPlacesButton: String
    val mapsSourcesTitle: String
    val openInMaps: String
    // Profile, Banners, Themes, Fonts, App Lock, Permissions
    val interestsStat: String
    val matchesStat: String
    val chatsStat: String
    val myCulturalBadge: String
    val myInterests: String
    val customizeBanner: String
    val mySavedNotesShortcut: String
    val editProfile: String
    val settings: String
    val helpSafety: String
    val aboutApp: String
    val themeCatalogLabel: String
    val fontCatalogLabel: String
    val themeModeLabel: String
    val modeSystem: String
    val modeLight: String
    val modeDark: String
    val languageLabel: String
    val bikramSambatToggle: String
    val reducedMotionToggle: String
    val visibilityToggle: String
    val notificationsToggle: String
    val discreetNotificationsToggle: String
    val quietHoursToggle: String
    val appLockTitle: String
    val appLockToggle: String
    val appLockSubtitle: String
    val unlockAppButton: String
    val appLockedTitle: String
    val appLockedBody: String
    val permissionsHubTitle: String
    val permissionGranted: String
    val permissionRequest: String
    val blockedUsersLabel: String
    val unblock: String
    val exportDataLabel: String
    val signOutLabel: String
    val deleteAccountLabel: String
    val deleteAccountConfirm: String
    val offlineNotice: String
    val developerCredit: String
    val secretInviteCodeTitle: String
    val refreshLabel: String
    val playQuizCta: String
    // v6.0 MAX additions
    val showOnlineStatusToggle: String
    val hapticFeedbackToggle: String
    val dailyRemindersToggle: String
    val ringtonesSectionTitle: String
    val callRingtoneLabel: String
    val messageRingtoneLabel: String
    val notificationRingtoneLabel: String
    val searchByIdTitle: String
    val searchByIdPlaceholder: String
    val myUserIdLabel: String
    val disclaimerTitle: String
    val disclaimerBody: String
    val disclaimerAcceptButton: String
    val sendHdPhotoLabel: String
    val sendVideoLabel: String
    val hdVoiceLabel: String
    val speakerLabel: String
    // v6.1 Media & Privacy
    val privacySectionTitle: String
    val disappearingMediaLabel: String
    val disappearingMediaSubtitle: String
    val disappearingMediaPolicyNote: String
    val downloadSaveLabel: String
    val savedToDeviceLabel: String
    // v7.1 Elite Updates & Daily Interest Quota
    val dailyInterestCooldownBanner: String
    val multipleInterestDeniedLabel: String
    val appUpdatesSectionTitle: String
    val autoUpdateCheckToggle: String
    val checkGithubUpdateButton: String
    val downloadLatestGithubButton: String
    val updateAvailableTitle: String
    val upToDateMessage: String
    val viewWhatsNewButton: String
    // v7.5 EXTREME additions
    val fixedMatchTitle: String
    val fixedMatchActiveBanner: String
    val openActiveChatButton: String
    val unmatchActionLabel: String
    val unmatchConfirmTitle: String
    val unmatchConfirmBody: String
    val scheduleMessageTitle: String
    val scheduleMessageButton: String
    val scheduledQueueHeader: String
    val customRemindersTitle: String
    val customRemindersSubtitle: String
    val addCustomReminderCta: String
    val autoAcceptInterestsToggle: String
    val autoAcceptInterestsSubtitle: String
    val callApproveButton: String
    val callCallerApprovedLabel: String
    val callCalleeApprovedLabel: String
    val callPendingApprovalLabel: String
    val callAutoApproveToggle: String
    val callAutoApproveDelayLabel: String
    val fixedMatchToggleLabel: String
    val fixedMatchToggleSubtitleOn: String
    val fixedMatchToggleSubtitleOff: String
    // v8.0 Mintice additions
    val appearanceSectionTitle: String
    val appearanceSectionSubtitle: String
    val uiStyleActiveBadge: String
    val sendDocumentLabel: String
    val openDocumentLabel: String
    // SummerShot 9.1 additions
    val homepageWallpaperTitle: String
    val homepageWallpaperSubtitle: String
    val importWallpaperFromGallery: String
    val changeWallpaper: String
    val removeWallpaper: String
    val wallpaperUpdatedToast: String
    val wallpaperRemovedToast: String
    val wallpaperPortraitOnlyError: String
    val highRefreshRateToggle: String
    val highRefreshRateSubtitle: String
    val highRefreshRateBatterySaverNote: String
    val sendStickerLabel: String
    val stickerLabel: String
    val stickerInvalidFormatError: String
    val scheduleMediaAttachLabel: String
    val scheduleEditRescheduleLabel: String
    val scheduleUpdatedToast: String
    val scheduleSendingLabel: String
    val scheduleRetryingLabel: String
    val schedulePickDateTimeLabel: String
    val scheduleVoiceAttachLabel: String
}

object AppStrings {
    val Nepali: LocalizedStrings = object : LocalizedStrings {
        override val appName = "मेरो मायालु"
        override val tagline = "Timro saath sadhai ❤️"
        override val continueWithGoogle = "Google बाट जारी राख्नुहोस्"
        override val signingIn = "साइन इन हुँदैछ..."
        override val privacyNoticeSummary = "सम्मानजनक र आपसी सहमतिमा आधारित नेपाली भेटघाट। १८+ मात्र।"
        override val termsLabel = "सेवा सर्तहरू"
        override val privacyLabel = "गोपनीयता नीति"
        override val close = "बन्द गर्नुहोस्"
        override val back = "पछाडि"
        override val next = "अगाडि"
        override val publishProfile = "प्रोफाइल प्रकाशित गर्नुहोस्"
        override val saveChanges = "सुरक्षित गर्नुहोस्"
        override val cancel = "रद्द गर्नुहोस्"
        override val confirm = "पुष्टि गर्नुहोस्"
        override val retry = "पुनः प्रयास गर्नुहोस्"
        override val navHome = "गृह"
        override val navLikes = "चासो"
        override val navExplore = "विचार"
        override val navCulture = "संस्कृति"
        override val navProfile = "प्रोफाइल"
        override val tabNearby = "नजिकै"
        override val tabForYou = "तपाईंको लागि"
        override val tabAllNepal = "सम्पदा"
        override val notInterested = "रुचि छैन"
        override val interested = "चासो छ"
        override val verifiedBadge = "प्रमाणित १८+"
        override val activeRequestBanner = "तपाईंको एउटा पठाइएको अनुरोध प्रतीक्षामा छ। अरू अनुरोध पठाउन अघि निर्णय वा फिर्ता लिनुहोस्।"
        override val emptyDiscoveryTitle = "अहिले कोही नयाँ प्रोफाइल भेटिएन"
        override val emptyDiscoveryBody = "फिल्टर परिवर्तन गर्नुहोस् वा पछि फेरि जाँच गर्नुहोस्। हामी कहिल्यै नक्कली प्रोफाइल देखाउँदैनौं।"
        override val resetFilters = "सबै क्षेत्र हेर्नुहोस्"
        override val dismissedUndo = "प्रोफाइल हटाइयो"
        override val undo = "फिर्ता लिनुहोस्"
        override val interestSentTitle = "चासो पठाइयो!"
        override val interestSentSubtitle = "अब %s को स्वीकृतिको प्रतीक्षामा छ। दुवैको सहमति पछि मात्र च्याट खुल्नेछ।"
        override val keepExploring = "खोज जारी राख्नुहोस्"
        override val viewProfile = "प्रोफाइल हेर्नुहोस्"
        override val exploreMore = "थप अन्वेषण गर्नुहोस्"
        override val incomingTab = "आएका"
        override val outgoingTab = "पठाइएका"
        override val chatsTab = "कुराकानी"
        override val approve = "स्वीकार गर्नुहोस्"
        override val decline = "अस्वीकार"
        override val withdraw = "फिर्ता लिनुहोस्"
        override val waitingApproval = "स्वीकृतिको प्रतीक्षामा"
        override val emptyIncomingTitle = "अहिले कुनै आएको अनुरोध छैन"
        override val emptyIncomingBody = "कसैले तपाईंप्रति चासो पठाउँदा यहाँ देखिनेछ।"
        override val emptyOutgoingTitle = "कुनै पठाइएको अनुरोध छैन"
        override val emptyOutgoingBody = "एक पटकमा एउटा सक्रिय अनुरोध मात्र पठाउन सकिन्छ।"
        override val emptyChatsTitle = "अहिलेसम्म कुनै आपसी कुराकानी छैन"
        override val emptyChatsBody = "दुवै पक्षको स्वीकृति पछि मात्र निजी च्याट सुरु हुन्छ।"
        override val mutualConnectionTitle = "आपसी जडान बन्यो!"
        override val mutualConnectionBody = "तपाईं र %s अब सुरक्षित निजी कुराकानी गर्न सक्नुहुन्छ।"
        override val sayHello = "नमस्ते भन्नुहोस्"
        override val typeMessageHint = "सन्देश लेख्नुहोस्..."
        override val send = "पठाउनुहोस्"
        override val recordVoiceHint = "आवाज रेकर्ड गर्न थिच्नुहोस्"
        override val recordingVoice = "रेकर्ड हुँदैछ..."
        override val voicePreviewReady = "आवाज सन्देश तयार छ"
        override val micPermissionNeeded = "आवाज सन्देश पठाउन माइक्रोफोन अनुमति आवश्यक छ।"
        override val chatMutedBadge = "म्युट गरिएको"
        override val muteChat = "च्याट म्युट गर्नुहोस्"
        override val unmuteChat = "अनम्युट गर्नुहोस्"
        override val blockUser = "प्रयोगकर्ता ब्लक गर्नुहोस्"
        override val reportUser = "रिपोर्ट गर्नुहोस्"
        override val emptyMessages = "सभ्य र न्यानो अभिवादनबाट कुराकानी सुरु गर्नुहोस्।"
        override val deleteMessageLabel = "सन्देश मेटाउनुहोस्"
        override val deleteMessageConfirm = "यो सन्देश वा आवाज सन्देश स्थायी रूपमा मेटिनेछ। जारी राख्नुहुन्छ?"
        override val onboardingTitle = "प्रोफाइल सेटअप"
        override val stepIdentity = "पहिचान र उमेर"
        override val stepGender = "लिङ्ग छनोट"
        override val stepPhoto = "प्रोफाइल फोटो"
        override val stepAbout = "तपाईंको बारेमा"
        override val stepInterests = "रुचि र संस्कृति"
        override val stepLocation = "जिल्ला र स्थान"
        override val stepPreferences = "प्राथमिकता र सर्त"
        override val displayNameLabel = "प्रदर्शन नाम"
        override val dobLabel = "जन्म मिति ई.सं. (YYYY-MM-DD)"
        override val dobHint = "जस्तै: 2000-05-14 (सार्वजनिक हुँदैन)"
        override val dobModeAd = "अङ्ग्रेजी (AD)"
        override val dobModeBs = "नेपाली (वि.सं.)"
        override val dobBsLabel = "जन्म मिति वि.सं. (YYYY-MM-DD)"
        override val dobBsHint = "जस्तै: 2057-02-01 (वि.सं. २०००–२०९०)"
        override val age18Error = "मेरो मायालु प्रयोग गर्न कम्तीमा १८ वर्ष पूरा भएको हुनुपर्छ।"
        override val genderLabel = "लिङ्ग (अनिवार्य)"
        override val genderMale = "पुरुष (Male)"
        override val genderFemale = "महिला (Female)"
        override val genderEligibilityNote = "पुरुष खाताले योग्य महिला प्रोफाइल र महिला खाताले योग्य पुरुष प्रोफाइल मात्र देख्छन्।"
        override val selectPhoto = "ग्यालरी / फोटोबाट छान्नुहोस्"
        override val browseFoldersPhoto = "फाइल वा फोल्डरबाट छान्नुहोस् (JPG/PNG/WEBP)"
        override val takePhoto = "क्यामेराबाट खिच्नुहोस्"
        override val photoRequiredNote = "प्रोफाइल फोटो ऐच्छिक (Optional) छ। फोटो नराखे सुन्दर नेपाली अवतार देखिनेछ र पछि जतिबेला पनि थप्न वा हटाउन सकिन्छ।"
        override val bioLabel = "छोटो परिचय"
        override val lookingForLabel = "कस्तो सम्बन्ध खोज्दै हुनुहुन्छ?"
        override val promptsLabel = "नेपाली सांस्कृतिक प्रश्न र उत्तर (आफ्नै लेख्न सकिने)"
        override val customPromptQuestionLabel = "आफ्नै प्रश्न (ऐच्छिक)"
        override val customPromptAnswerLabel = "तपाईंको उत्तर"
        override val addCustomPrompt = "प्रश्न र उत्तर थप्नुहोस्"
        override val customInterestLabel = "आफ्नै रुचि थप्नुहोस्"
        override val addCustomInterest = "थप्नुहोस्"
        override val culturalBadgeLabel = "सांस्कृतिक पहिचान ब्याज (ऐच्छिक)"
        override val provinceLabel = "प्रदेश"
        override val districtLabel = "जिल्ला"
        override val municipalityLabel = "नगरपालिका / शहर"
        override val detectCity = "नजिकको शहर पत्ता लगाउनुहोस्"
        override val locationPrivacyNote = "घरको ठेगाना वा प्रत्यक्ष स्थान कहिल्यै सार्वजनिक गरिँदैन।"
        override val acceptTermsCheckbox = "म १८+ हुँ र सेवा सर्त तथा गोपनीयता नीति स्वीकार गर्छु।"
        override val momentsTitle = "विचार र संस्कृति"
        override val momentsFeedTab = "विचार र तस्बिर"
        override val savedNotesTab = "सुरक्षित नोटहरू"
        override val todosTab = "कार्यसूची (To-Do)"
        override val shareThoughtCta = "नयाँ विचार वा सांस्कृतिक तस्बिर पोस्ट गर्नुहोस्"
        override val thoughtPlaceholder = "आजको चिया गफ, कविता वा सांस्कृतिक अनुभव लेख्नुहोस्..."
        override val savePostNote = "नोट सुरक्षित गर्नुहोस्"
        override val addPersonalNote = "नयाँ नोट लेख्नुहोस्"
        override val addTodoCta = "नयाँ कार्य थप्नुहोस्"
        override val noteSavedToast = "तपाईंको व्यक्तिगत नोटमा सुरक्षित गरियो।"
        override val postPublishedToast = "तपाईंको विचार प्रत्यक्ष प्रकाशित भयो!"
        override val emptyMomentsTitle = "अहिलेसम्म कुनै सांस्कृतिक पोस्ट छैन"
        override val emptyMomentsBody = "कमल बटन वा माथिको पोस्ट बटनबाट आफ्नो विचार र तस्बिर साझा गर्नुहोस्।"
        override val emptyNotesTitle = "कुनै सुरक्षित नोट छैन"
        override val emptyNotesBody = "कुनै पोस्टबाट 'नोटमा राख्नुहोस्' थिच्नुहोस् वा आफ्नै व्यक्तिगत नोट बनाउनुहोस्।"
        override val emptyTodosTitle = "कुनै कार्यसूची छैन"
        override val emptyTodosBody = "भेटघाट तयारी, दैनिक कार्य वा व्यक्तिगत लक्ष्यहरू यहाँ व्यवस्थित गर्नुहोस्।"
        override val icebreakerButton = "नेपाली गफ आइडिया"
        override val cultureTitle = "नेपाली संस्कृति र सम्पदा"
        override val festivalsSection = "चाडपर्व पात्रो"
        override val festivalCountdownTitle = "आगामी चाडपर्व काउन्टडाउन"
        override val heritageSection = "नेवारी र नेपाली सम्पदा"
        override val dateSpotsTitle = "भेटघाट र सम्पदा स्थल खोज्नुहोस्"
        override val dateSpotsSubtitle = "वास्तविक Google Maps जानकारीमा आधारित शान्त चिया, मःमः र सम्पदा स्थलहरू।"
        override val searchPlacesHint = "जस्तै: पाटनको शान्त चिया पसल वा मन्दिर..."
        override val findPlacesButton = "स्थलहरू खोज्नुहोस्"
        override val mapsSourcesTitle = "प्रमाणित स्रोतहरू"
        override val openInMaps = "नक्सामा खोल्नुहोस्"
        override val interestsStat = "चासो"
        override val matchesStat = "जडान"
        override val chatsStat = "कुराकानी"
        override val myCulturalBadge = "मेरो सांस्कृतिक ब्याज"
        override val myInterests = "मेरा रुचिहरू"
        override val customizeBanner = "ब्यानर बदल्नुहोस्"
        override val mySavedNotesShortcut = "मेरा सुरक्षित नोटहरू"
        override val editProfile = "प्रोफाइल सम्पादन"
        override val settings = "सेटिङहरू"
        override val helpSafety = "सुरक्षा र मद्दत"
        override val aboutApp = "मेरो मायालुको बारेमा"
        override val themeCatalogLabel = "नेपाली विषयवस्तु र सौन्दर्य (२० थिमहरू)"
        override val fontCatalogLabel = "फन्ट शैली (२२ फन्टहरू)"
        override val themeModeLabel = "प्रकाश / अँध्यारो मोड"
        override val modeSystem = "प्रणाली"
        override val modeLight = "उज्यालो"
        override val modeDark = "अँध्यारो"
        override val languageLabel = "भाषा (Language)"
        override val bikramSambatToggle = "विक्रम संवत् (वि.सं.) मिति देखाउनुहोस्"
        override val reducedMotionToggle = "कम एनिमेसन (Reduced Motion)"
        override val visibilityToggle = "खोजमा मेरो प्रोफाइल देखाउनुहोस्"
        override val notificationsToggle = "सूचनाहरू सक्षम गर्नुहोस्"
        override val discreetNotificationsToggle = "गोप्य लक-स्क्रिन सूचना"
        override val quietHoursToggle = "शान्त समय (राति १० - बिहान ७)"
        override val appLockTitle = "सुरक्षा र एप लक"
        override val appLockToggle = "बायोमेट्रिक / पिन एप लक"
        override val appLockSubtitle = "एप खोल्दा फोनको औंठाछाप, फेस वा पिन/प्याटर्न माग्छ।"
        override val unlockAppButton = "अनलक गर्नुहोस्"
        override val appLockedTitle = "मेरो मायालु लक गरिएको छ"
        override val appLockedBody = "अगाडि बढ्न फोनको बायोमेट्रिक वा पिन प्रमाणित गर्नुहोस्।"
        override val permissionsHubTitle = "अनुमति र पहुँच केन्द्र"
        override val permissionGranted = "स्वीकृत"
        override val permissionRequest = "अनुमति दिनुहोस्"
        override val blockedUsersLabel = "ब्लक गरिएका प्रयोगकर्ताहरू"
        override val unblock = "अनब्लक"
        override val exportDataLabel = "मेरो डेटा निर्यात (PDF / CSV / TXT / JSON)"
        override val signOutLabel = "साइन आउट"
        override val deleteAccountLabel = "खाता स्थायी रूपमा मेटाउनुहोस्"
        override val deleteAccountConfirm = "यो कार्य फिर्ता गर्न सकिँदैन। तपाईंको प्रोफाइल र डेटा मेटिनेछ।"
        override val offlineNotice = "अफलाइन हुनुहुन्छ — सर्भर प्रमाणीकरण आवश्यक कार्यहरू रोकिएका छन्।"
        override val developerCredit = "राहुल शाहद्वारा मायाका साथ निर्मित"
        override val secretInviteCodeTitle = "गोप्य निमन्त्रणा कोड"
        override val refreshLabel = "ताजा पार्नुहोस्"
        override val playQuizCta = "नेपाली संस्कृति र भाषा क्विज खेल्नुहोस्"
        override val showOnlineStatusToggle = "वास्तविक समय अनलाइन स्थिति देखाउनुहोस्"
        override val hapticFeedbackToggle = "ह्याप्टिक भाइब्रेसन प्रतिक्रिया"
        override val dailyRemindersToggle = "दैनिक ३ पटक आत्मिय साथी रिमाइन्डर सूचना"
        override val ringtonesSectionTitle = "कलिङ, सन्देश र सूचना रिङटोनहरू"
        override val callRingtoneLabel = "भ्वाइस कल रिङटोन"
        override val messageRingtoneLabel = "सन्देश टोन"
        override val notificationRingtoneLabel = "सूचना टोन"
        override val searchByIdTitle = "प्रयोगकर्ता ID बाट खोज्नुहोस्"
        override val searchByIdPlaceholder = "प्रयोगकर्ता UID / ID लेख्नुहोस्..."
        override val myUserIdLabel = "मेरो प्रयोगकर्ता ID"
        override val disclaimerTitle = "मेरो मायालु SummerShot 9.1 — नियम र नयाँ सुविधाहरू 🙏"
        override val disclaimerBody = "मेरो मायालु SummerShot 9.1 मा स्वागत छ!\n\n• पहिलो दिन र सुरुवाती संवादमा केवल साझा रुचि, संस्कृति, विचार र सम्मानजनक कुराकानी मात्र गर्नुहोस्।\n• १ दिनमा १ मात्र चासो र फिक्स म्याच (Fixed Match): पुरुष र महिलाले आपसी चासो स्वीकार गरी कुराकानी सुरु गरेपछि 'फिक्स म्याच' सक्रिय हुन्छ (सेटिङबाट अन/अफ गर्न वा च्याट मेनुबाट Unmatch गर्न सकिन्छ)।\n• SummerShot 9.1 का मुख्य अपडेट र नयाँ सुविधाहरू:\n  – कस्टम होमपेज वालपेपर: Appearance बाट ठाडो (Portrait) फोटो ग्यालरीबाट छानी होमपेजमा सजाउनुहोस्।\n  – स्वतः उच्च रिफ्रेस रेट (60Hz/90Hz/120Hz+): ब्याट्री बचतको सम्मान गर्दै सहज र चिल्लो एनिमेसन र नेभिगेसन।\n  – ग्यालरीबाट कस्टम स्टिकर: पारदर्शिता र उच्च गुणस्तर सुरक्षित राख्दै PNG/WEBP/GIF स्टिकर च्याटमा पठाउनुहोस्।\n  – समयबद्ध फोटो, भिडियो र आवाज सन्देश: निश्चित मिति/समयमा स्वतः पठाउन, सार्न, सम्पादन वा रद्द गर्न सकिन्छ।\n  – सम्पदा र भेटघाट स्थल खोज सुधार तथा न्यानो हल्का एनिमेसनहरू।\n  – सधैं GitHub बाट नवीनतम APK अपडेट डाउनलोड गर्नुहोस्।"
        override val disclaimerAcceptButton = "म नियम बुझ्दछु र सहमत छु"
        override val sendHdPhotoLabel = "HD फोटो"
        override val sendVideoLabel = "भिडियो"
        override val hdVoiceLabel = "HD भ्वाइस कल (१६ kHz)"
        override val speakerLabel = "स्पिकरफोन"
        override val privacySectionTitle = "गोपनीयता (Privacy)"
        override val disappearingMediaLabel = "अस्थायी मिडिया (Disappearing Media)"
        override val disappearingMediaSubtitle = "च्याटमा पठाइएका नयाँ फोटो र भिडियोहरू स्वतः हट्ने समय"
        override val disappearingMediaPolicyNote = "नोट: समय समाप्त भएपछि फोटो/भिडियो दुवै सहभागीको च्याट, क्यास र क्लाउड भण्डारणबाट स्वतः हट्छन्। तर प्राप्तकर्ताले पहिले नै आफ्नो फोनमा डाउनलोड गरी सेभ गरेका प्रतिलिपिहरू टाढैबाट हटाउन सकिँदैन।"
        override val downloadSaveLabel = "सेभ गर्नुहोस्"
        override val savedToDeviceLabel = "फोनमा सेभ भयो"
        override val dailyInterestCooldownBanner = "दैनिक १ चासो सीमा सक्रिय छ — अर्को चासो %s पछि पठाउन सकिनेछ। एउटै प्रोफाइलमा दोहोरो चासो पठाउन निषेध छ।"
        override val multipleInterestDeniedLabel = "पहिले नै चासो पठाइसकियो (दोहोरो निषेध)"
        override val appUpdatesSectionTitle = "संस्करण र GitHub अपडेट (SummerShot 9.1)"
        override val autoUpdateCheckToggle = "एप खोल्दा GitHub बाट स्वतः नयाँ संस्करण जाँच गर्नुहोस्"
        override val checkGithubUpdateButton = "GitHub मा नयाँ संस्करण जाँच गर्नुहोस्"
        override val downloadLatestGithubButton = "GitHub बाट नवीनतम APK डाउनलोड गर्नुहोस्"
        override val updateAvailableTitle = "नयाँ संस्करण उपलब्ध छ!"
        override val upToDateMessage = "तपाईं पहिले नै नवीनतम संस्करण चलाउँदै हुनुहुन्छ।"
        override val viewWhatsNewButton = "SummerShot 9.1 सुविधा र निर्देशिका हेर्नुहोस्"
        override val fixedMatchTitle = "फिक्स म्याच सक्रिय 🔒"
        override val fixedMatchActiveBanner = "%s सँग फिक्स म्याच सक्रिय छ। कुराकानी चलिरहेसम्म अरूलाई चासो पठाउन वा अरूको चासो लिन मिल्दैन।"
        override val openActiveChatButton = "सक्रिय च्याट खोल्नुहोस्"
        override val unmatchActionLabel = "म्याच अन्त्य गर्नुहोस् (Unmatch)"
        override val unmatchConfirmTitle = "फिक्स म्याच अन्त्य गर्नुहुन्छ?"
        override val unmatchConfirmBody = "Unmatch गरेपछि दुवै जनाको फिक्स म्याच लक हट्छ र कुराकानी बन्द हुन्छ।"
        override val scheduleMessageTitle = "समयबद्ध सन्देश पठाउनुहोस्"
        override val scheduleMessageButton = "सन्देश समय तय गर्नुहोस्"
        override val scheduledQueueHeader = "पठाउन बाँकी समयबद्ध सन्देशहरू"
        override val customRemindersTitle = "कस्टम इभेन्ट रिमाइन्डर"
        override val customRemindersSubtitle = "आफ्नै मिति, समय वा अवधिमा विशेष रिमाइन्डर सेट गर्नुहोस्"
        override val addCustomReminderCta = "नयाँ रिमाइन्डर थप्नुहोस्"
        override val autoAcceptInterestsToggle = "आएका चासो स्वतः स्वीकार गर्नुहोस् (ऐच्छिक)"
        override val autoAcceptInterestsSubtitle = "अन हुँदा आएको पहिलो चासो स्वतः स्वीकृत भई फिक्स म्याच बन्छ"
        override val callApproveButton = "कल स्वीकृत गर्नुहोस्"
        override val callCallerApprovedLabel = "कल गर्ने: स्वीकृत"
        override val callCalleeApprovedLabel = "तपाईं/प्राप्तकर्ता: स्वीकृत"
        override val callPendingApprovalLabel = "स्वीकृति बाँकी"
        override val callAutoApproveToggle = "कस्टम समयमा स्वतः कल स्वीकृति"
        override val callAutoApproveDelayLabel = "स्वत: कल स्वीकृति समय (सेकेन्ड)"
        override val fixedMatchToggleLabel = "फिक्स म्याच मोड (Fixed Match)"
        override val fixedMatchToggleSubtitleOn = "सक्रिय हुँदा कुराकानी चलिरहेसम्म अरूलाई चासो पठाउन वा लिन रोकिन्छ।"
        override val fixedMatchToggleSubtitleOff = "बन्द हुँदा कुराकानी चलिरहँदा पनि अरू प्रोफाइलमा चासो पठाउन वा स्वीकार गर्न सकिन्छ।"
        override val appearanceSectionTitle = "रूप र विश्वव्यापी UI शैली (Appearance)"
        override val appearanceSectionSubtitle = "तुरुन्त सम्पूर्ण एपमा लागू हुने दृश्य शैली छान्नुहोस् — तपाईंको रोजाइ स्वतः सुरक्षित रहन्छ।"
        override val uiStyleActiveBadge = "सक्रिय"
        override val sendDocumentLabel = "कागजात / फाइल"
        override val openDocumentLabel = "खोल्नुहोस्"
        override val homepageWallpaperTitle = "कस्टम होमपेज वालपेपर"
        override val homepageWallpaperSubtitle = "ग्यालरीबाट ठाडो (Portrait) फोटो छानी होमपेजमा सजाउनुहोस्।"
        override val importWallpaperFromGallery = "ग्यालरीबाट छान्नुहोस्"
        override val changeWallpaper = "वालपेपर बदल्नुहोस्"
        override val removeWallpaper = "वालपेपर हटाउनुहोस्"
        override val wallpaperUpdatedToast = "होमपेज वालपेपर अपडेट गरियो!"
        override val wallpaperRemovedToast = "होमपेज वालपेपर हटाइयो।"
        override val wallpaperPortraitOnlyError = "कृपया होमपेज वालपेपरका लागि ठाडो (Portrait) फोटो मात्र छान्नुहोस्।"
        override val highRefreshRateToggle = "स्वतः उच्च रिफ्रेस रेट (90Hz/120Hz+)"
        override val highRefreshRateSubtitle = "फोनको स्क्रिन क्षमता अनुसार चिल्लो स्क्रोल र एनिमेसन स्वतः सक्रिय राख्छ।"
        override val highRefreshRateBatterySaverNote = "ब्याट्री सेभर सक्रिय भएकोले उर्जा बचत मोड लागू छ।"
        override val sendStickerLabel = "स्टिकर"
        override val stickerLabel = "स्टिकर"
        override val stickerInvalidFormatError = "कृपया स्टिकरको लागि मान्य PNG, WEBP वा GIF फाइल मात्र छान्नुहोस्।"
        override val scheduleMediaAttachLabel = "मिडिया जोड्नुहोस् (फोटो / भिडियो / आवाज)"
        override val scheduleEditRescheduleLabel = "सम्पादन / समय सार्नुहोस्"
        override val scheduleUpdatedToast = "समयबद्ध सन्देश अपडेट गरियो।"
        override val scheduleSendingLabel = "पठाइँदैछ..."
        override val scheduleRetryingLabel = "नेटवर्क प्रतीक्षामा — पुनः प्रयास हुनेछ"
        override val schedulePickDateTimeLabel = "मिति र समय छान्नुहोस्"
        override val scheduleVoiceAttachLabel = "आवाज रेकर्ड"
    }

    val English: LocalizedStrings = object : LocalizedStrings {
        override val appName = "Mero Mayalu"
        override val tagline = "Timro saath sadhai ❤️"
        override val continueWithGoogle = "Continue with Google"
        override val signingIn = "Signing in..."
        override val privacyNoticeSummary = "Respectful Nepali discovery with mutual-consent messaging. 18+ only."
        override val termsLabel = "Terms of Service"
        override val privacyLabel = "Privacy Policy"
        override val close = "Close"
        override val back = "Back"
        override val next = "Next"
        override val publishProfile = "Publish Profile"
        override val saveChanges = "Save Changes"
        override val cancel = "Cancel"
        override val confirm = "Confirm"
        override val retry = "Retry"
        override val navHome = "Home"
        override val navLikes = "Likes"
        override val navExplore = "Moments"
        override val navCulture = "Culture"
        override val navProfile = "Profile"
        override val tabNearby = "Nearby"
        override val tabForYou = "For You"
        override val tabAllNepal = "Heritage"
        override val notInterested = "Not Interested"
        override val interested = "Interested"
        override val verifiedBadge = "Verified 18+"
        override val activeRequestBanner = "You have 1 pending outgoing request. Browse freely; withdraw or wait for a decision before sending another."
        override val emptyDiscoveryTitle = "No new eligible profiles right now"
        override val emptyDiscoveryBody = "Try widening your filter or check back soon. We never display fake or seeded member profiles."
        override val resetFilters = "View All Regions"
        override val dismissedUndo = "Profile dismissed"
        override val undo = "Undo"
        override val interestSentTitle = "Interest Sent!"
        override val interestSentSubtitle = "Now waiting for %s to approve your interest. Chat unlocks only after mutual agreement."
        override val keepExploring = "Keep Exploring"
        override val viewProfile = "View Profile"
        override val exploreMore = "Explore More"
        override val incomingTab = "Incoming"
        override val outgoingTab = "Outgoing"
        override val chatsTab = "Chats"
        override val approve = "Approve"
        override val decline = "Decline"
        override val withdraw = "Withdraw"
        override val waitingApproval = "Waiting for approval"
        override val emptyIncomingTitle = "No incoming requests yet"
        override val emptyIncomingBody = "When someone sends you an interest request, you can review and approve or decline here."
        override val emptyOutgoingTitle = "No outgoing requests"
        override val emptyOutgoingBody = "You may send one active outgoing interest request at a time."
        override val emptyChatsTitle = "No mutual connections yet"
        override val emptyChatsBody = "Private chat unlocks only after a recipient approves an interest request."
        override val mutualConnectionTitle = "Mutual Connection!"
        override val mutualConnectionBody = "You and %s have both agreed to connect. Private chat is now open."
        override val sayHello = "Say Hello"
        override val typeMessageHint = "Type a message..."
        override val send = "Send"
        override val recordVoiceHint = "Tap to record voice note"
        override val recordingVoice = "Recording voice note..."
        override val voicePreviewReady = "Voice note ready to send"
        override val micPermissionNeeded = "Microphone permission is needed only when recording a voice note."
        override val chatMutedBadge = "Muted"
        override val muteChat = "Mute conversation"
        override val unmuteChat = "Unmute conversation"
        override val blockUser = "Block user"
        override val reportUser = "Report user"
        override val emptyMessages = "Start with a warm, respectful greeting."
        override val deleteMessageLabel = "Delete permanently"
        override val deleteMessageConfirm = "This message or voice note will be permanently deleted for everyone."
        override val onboardingTitle = "Profile Setup"
        override val stepIdentity = "Identity & Age"
        override val stepGender = "Gender Selection"
        override val stepPhoto = "Profile Photo"
        override val stepAbout = "About You"
        override val stepInterests = "Interests & Culture"
        override val stepLocation = "District & City"
        override val stepPreferences = "Preferences & Terms"
        override val displayNameLabel = "Display Name"
        override val dobLabel = "Date of Birth AD (YYYY-MM-DD)"
        override val dobHint = "Example: 2000-05-14 (kept strictly private)"
        override val dobModeAd = "English (AD)"
        override val dobModeBs = "Nepali (BS)"
        override val dobBsLabel = "Nepali Date of Birth BS (YYYY-MM-DD)"
        override val dobBsHint = "Example: 2057-02-01 (2000–2090 BS)"
        override val age18Error = "You must be at least 18 years old to use Mero Mayalu."
        override val genderLabel = "Gender (Required)"
        override val genderMale = "Male"
        override val genderFemale = "Female"
        override val genderEligibilityNote = "Male accounts discover eligible Female profiles only; Female accounts discover eligible Male profiles only."
        override val selectPhoto = "Choose from Gallery / Photos"
        override val browseFoldersPhoto = "Browse Files & Folders (JPG/PNG/WEBP)"
        override val takePhoto = "Take Photo with Camera"
        override val photoRequiredNote = "Profile photos are optional — skip now to use a custom Nepali lotus avatar, or upload up to 4 photos anytime."
        override val bioLabel = "Short Bio"
        override val lookingForLabel = "What are you looking for?"
        override val promptsLabel = "Nepali Cultural Prompts & Answers (Custom Supported)"
        override val customPromptQuestionLabel = "Custom Prompt Question"
        override val customPromptAnswerLabel = "Your Answer"
        override val addCustomPrompt = "Add Prompt Answer"
        override val customInterestLabel = "Add Custom Interest"
        override val addCustomInterest = "Add"
        override val culturalBadgeLabel = "Optional Cultural Badge"
        override val provinceLabel = "Province"
        override val districtLabel = "District"
        override val municipalityLabel = "Municipality / City"
        override val detectCity = "Use Coarse City"
        override val locationPrivacyNote = "Your exact home address or live GPS is never published."
        override val acceptTermsCheckbox = "I confirm I am 18+ and accept the Terms & Privacy Policy."
        override val momentsTitle = "Cultural Moments & Thoughts"
        override val momentsFeedTab = "Thoughts"
        override val savedNotesTab = "Notes"
        override val todosTab = "To-Do List"
        override val shareThoughtCta = "Share a thought or culture photo"
        override val thoughtPlaceholder = "Share a reflection, poem, chiya moment, or Nepali tradition..."
        override val savePostNote = "Save to Notes"
        override val addPersonalNote = "Write a Note"
        override val addTodoCta = "Add To-Do Task"
        override val noteSavedToast = "Saved to your private notes."
        override val postPublishedToast = "Cultural moment posted live!"
        override val emptyMomentsTitle = "No cultural moments yet"
        override val emptyMomentsBody = "Tap above to share your first cultural thought or photo with the community."
        override val emptyNotesTitle = "No saved notes yet"
        override val emptyNotesBody = "Save any post with a personal reflection or create your own private cultural note."
        override val emptyTodosTitle = "Your To-Do list is clear"
        override val emptyTodosBody = "Organize meetup prep, personal tasks, or cultural plans right inside Mero Mayalu."
        override val icebreakerButton = "Nepali Icebreaker Idea"
        override val cultureTitle = "Nepali Culture & Heritage"
        override val festivalsSection = "Festival Calendar"
        override val festivalCountdownTitle = "Upcoming Festival Countdown"
        override val heritageSection = "Newari & Nepali Heritage"
        override val dateSpotsTitle = "Heritage & Meetup Spot Finder"
        override val dateSpotsSubtitle = "Live place discovery grounded in Google Maps for cozy chiya, momo, and heritage walks."
        override val searchPlacesHint = "e.g., Cozy chiya cafe or temple walk in Patan..."
        override val findPlacesButton = "Discover Places"
        override val mapsSourcesTitle = "Verified Sources"
        override val openInMaps = "Open in Maps"
        override val interestsStat = "Interests"
        override val matchesStat = "Matches"
        override val chatsStat = "Chats"
        override val myCulturalBadge = "My Cultural Badge"
        override val myInterests = "My Interests"
        override val customizeBanner = "Customize Banner"
        override val mySavedNotesShortcut = "My Saved Post Notes"
        override val editProfile = "Edit Profile"
        override val settings = "Settings"
        override val helpSafety = "Safety & Help"
        override val aboutApp = "About Mero Mayalu"
        override val themeCatalogLabel = "Nepali Aesthetic Themes (20 Themes)"
        override val fontCatalogLabel = "Font Style (22 Fonts)"
        override val themeModeLabel = "Appearance Mode"
        override val modeSystem = "System"
        override val modeLight = "Light"
        override val modeDark = "Dark"
        override val languageLabel = "Language"
        override val bikramSambatToggle = "Show Bikram Sambat (BS) Dates"
        override val reducedMotionToggle = "Reduced Motion"
        override val visibilityToggle = "Show My Profile in Discovery"
        override val notificationsToggle = "Enable Push Notifications"
        override val discreetNotificationsToggle = "Discreet Lock-Screen Previews"
        override val quietHoursToggle = "Quiet Hours (10 PM - 7 AM)"
        override val appLockTitle = "Security & App Lock"
        override val appLockToggle = "Native Biometric / Device PIN Lock"
        override val appLockSubtitle = "Requires fingerprint, face, or device PIN when opening or resuming Mero Mayalu."
        override val unlockAppButton = "Unlock App"
        override val appLockedTitle = "Mero Mayalu is Locked"
        override val appLockedBody = "Authenticate with your device biometric or PIN lock to continue."
        override val permissionsHubTitle = "Permissions & System Access"
        override val permissionGranted = "Allowed"
        override val permissionRequest = "Grant"
        override val blockedUsersLabel = "Blocked Users"
        override val unblock = "Unblock"
        override val exportDataLabel = "Export My Data (PDF / CSV / TXT / JSON)"
        override val signOutLabel = "Sign Out"
        override val deleteAccountLabel = "Delete Account Permanently"
        override val deleteAccountConfirm = "This cannot be undone. Your profile and settings will be deleted."
        override val offlineNotice = "You are offline — server-validated actions are paused."
        override val developerCredit = "Made with love by Rahul Shah"
        override val secretInviteCodeTitle = "Secret Invite Code"
        override val refreshLabel = "Refresh"
        override val playQuizCta = "Play Nepali Culture & Language Quiz"
        override val showOnlineStatusToggle = "Show Real-Time Online Status"
        override val hapticFeedbackToggle = "Haptic Vibration Feedback"
        override val dailyRemindersToggle = "Daily 3x Soulmate Encouragement Reminders"
        override val ringtonesSectionTitle = "Call, Message & Notification Ringtones"
        override val callRingtoneLabel = "Voice Call Ringtone"
        override val messageRingtoneLabel = "Message Tone"
        override val notificationRingtoneLabel = "Notification Tone"
        override val searchByIdTitle = "Search Member by User ID"
        override val searchByIdPlaceholder = "Paste or enter User ID..."
        override val myUserIdLabel = "My User ID"
        override val disclaimerTitle = "Mero Mayalu SummerShot 9.1 — Rules & What's New 🙏"
        override val disclaimerBody = "Welcome to Mero Mayalu SummerShot 9.1!\n\n• Respectful First-Day Chat: Keep early conversations focused on shared interests, Nepali culture, hobbies, and kindness—never pressure or share private contact numbers/addresses too early (18+ mutual consent).\n• Fixed Match System 🔒: When a Male and Female approve an interest and begin chatting, Fixed Match can lock additional interests until you Unmatch or toggle Fixed Match Mode in Settings.\n• What's New in SummerShot 9.1:\n  – Custom Homepage Wallpapers: Import any vertical/portrait gallery photo in Settings → Appearance for an instant custom homepage backdrop.\n  – Automatic High Refresh Rate: Adapts UI and bouncy micro-animations smoothly to 60Hz, 90Hz, and 120Hz+ panels while respecting Battery Saver.\n  – Custom Stickers in Chat: Send PNG, WEBP, and GIF gallery stickers with preserved alpha transparency and original aspect ratio.\n  – Scheduled Media Messages: Schedule Photo, Video, Voice, or Text messages with calendar date/time, edit/reschedule, and offline-resilient delivery.\n  – Faster Heritage & Meetup Spot Finder and responsive navigation transitions.\n  – Always check or download the latest APK directly from GitHub."
        override val disclaimerAcceptButton = "I Understand & Agree"
        override val sendHdPhotoLabel = "HD Photo"
        override val sendVideoLabel = "Video"
        override val hdVoiceLabel = "HD Voice (16 kHz)"
        override val speakerLabel = "Speaker"
        override val privacySectionTitle = "Privacy"
        override val disappearingMediaLabel = "Disappearing Media"
        override val disappearingMediaSubtitle = "Auto-delete timer for newly shared photos & videos"
        override val disappearingMediaPolicyNote = "Note: Expiration removes the shared media from both conversations, app cache, and cloud storage. Copies previously downloaded to a recipient's personal device cannot be remotely deleted."
        override val downloadSaveLabel = "Save"
        override val savedToDeviceLabel = "Saved"
        override val dailyInterestCooldownBanner = "Daily 1-interest limit active — next new interest unlocks in %s. Multiple interests on the same profile are denied by default."
        override val multipleInterestDeniedLabel = "Already Interested (Multiple Denied)"
        override val appUpdatesSectionTitle = "Version & GitHub Updates (SummerShot 9.1)"
        override val autoUpdateCheckToggle = "Auto-check GitHub for latest version on launch"
        override val checkGithubUpdateButton = "Check Latest Version on GitHub"
        override val downloadLatestGithubButton = "Download Latest APK from GitHub"
        override val updateAvailableTitle = "New Update Available on GitHub!"
        override val upToDateMessage = "You are running the latest version."
        override val viewWhatsNewButton = "View SummerShot 9.1 What's New & Rules"
        override val fixedMatchTitle = "Fixed Match Active 🔒"
        override val fixedMatchActiveBanner = "Fixed Match active with %s. Sending or accepting new interests is locked while you are talking."
        override val openActiveChatButton = "Open Active Chat"
        override val unmatchActionLabel = "Unmatch / End Fixed Match"
        override val unmatchConfirmTitle = "End Fixed Match?"
        override val unmatchConfirmBody = "Unmatching ends this conversation and unlocks both profiles for discovery again."
        override val scheduleMessageTitle = "Schedule Message"
        override val scheduleMessageButton = "Schedule Send"
        override val scheduledQueueHeader = "Scheduled Messages Queue"
        override val customRemindersTitle = "Custom Event Reminders"
        override val customRemindersSubtitle = "Add custom events and dates for automatic alerts"
        override val addCustomReminderCta = "Add Event Reminder"
        override val autoAcceptInterestsToggle = "Auto-Accept Incoming Interests (Optional)"
        override val autoAcceptInterestsSubtitle = "Automatically approve incoming requests into a Fixed Match when unlocked"
        override val callApproveButton = "Approve Call"
        override val callCallerApprovedLabel = "Caller: Approved"
        override val callCalleeApprovedLabel = "Callee: Approved"
        override val callPendingApprovalLabel = "Pending Approval"
        override val callAutoApproveToggle = "Auto-Approve Calls in Custom Time"
        override val callAutoApproveDelayLabel = "Call Auto-Approve Timer (seconds)"
        override val fixedMatchToggleLabel = "Fixed Match Mode"
        override val fixedMatchToggleSubtitleOn = "When ON, sending or accepting new interests is locked while you are talking with your match."
        override val fixedMatchToggleSubtitleOff = "When OFF, you can keep active chats open while still sending or accepting new interests."
        override val appearanceSectionTitle = "Appearance & Global UI Theme"
        override val appearanceSectionSubtitle = "Choose your global UI style applied live across the entire app and saved across restarts."
        override val uiStyleActiveBadge = "Active"
        override val sendDocumentLabel = "Document"
        override val openDocumentLabel = "Open"
        override val homepageWallpaperTitle = "Custom Homepage Wallpaper"
        override val homepageWallpaperSubtitle = "Import a vertical/portrait photo from your gallery for the discovery homepage."
        override val importWallpaperFromGallery = "Import from Gallery"
        override val changeWallpaper = "Change Wallpaper"
        override val removeWallpaper = "Remove Wallpaper"
        override val wallpaperUpdatedToast = "Homepage wallpaper applied!"
        override val wallpaperRemovedToast = "Homepage wallpaper removed."
        override val wallpaperPortraitOnlyError = "Please select a vertical/portrait photo for the homepage wallpaper."
        override val highRefreshRateToggle = "Auto High Refresh Rate (90Hz/120Hz+)"
        override val highRefreshRateSubtitle = "Automatically unlocks your display's highest smooth refresh rate while respecting Battery Saver."
        override val highRefreshRateBatterySaverNote = "Battery Saver active — conserving power automatically."
        override val sendStickerLabel = "Sticker"
        override val stickerLabel = "Sticker"
        override val stickerInvalidFormatError = "Choose a valid sticker image (PNG, WEBP, or GIF)."
        override val scheduleMediaAttachLabel = "Attach Media (Photo / Video / Voice)"
        override val scheduleEditRescheduleLabel = "Edit / Reschedule"
        override val scheduleUpdatedToast = "Scheduled message updated."
        override val scheduleSendingLabel = "Sending now..."
        override val scheduleRetryingLabel = "Waiting for network — retrying automatically"
        override val schedulePickDateTimeLabel = "Pick Date & Time"
        override val scheduleVoiceAttachLabel = "Record Voice"
    }

    fun forLanguage(language: AppLanguage): LocalizedStrings =
        if (language == AppLanguage.NEPALI) Nepali else English
}
