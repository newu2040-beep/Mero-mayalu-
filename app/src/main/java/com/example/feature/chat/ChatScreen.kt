package com.example.feature.chat

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.audio.MeroSoundAndHapticHelper
import com.example.core.designsystem.LocalMeroColors
import com.example.core.designsystem.LocalMeroFontFamily
import com.example.core.designsystem.LocalMeroUiStyle
import com.example.core.designsystem.MeroAvatarImage
import com.example.core.designsystem.MeroButton
import com.example.core.designsystem.MeroChip
import com.example.core.designsystem.MeroEmptyState
import com.example.core.designsystem.MeroIconButton
import com.example.core.designsystem.MeroMediaPreviewImage
import com.example.core.designsystem.MeroPresenceDot
import com.example.core.designsystem.MeroRadius
import com.example.core.designsystem.MeroScreenBackground
import com.example.core.designsystem.MeroSecondaryButton
import com.example.core.designsystem.MeroSpacing
import com.example.core.designsystem.MeroStickerImage
import com.example.core.designsystem.MeroSurfacePanel
import com.example.core.designsystem.MeroType
import com.example.core.designsystem.MeroUiStyle
import com.example.core.designsystem.meroStyledSurface
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import com.example.core.designsystem.MeroCard
import com.example.core.designsystem.MeroInput
import com.example.core.domain.ChatMessage
import com.example.core.domain.Conversation
import com.example.core.domain.MeetupInvitation
import com.example.core.domain.PublicProfile
import com.example.core.domain.ScheduledMessage
import com.example.core.localization.AppLanguage
import com.example.core.localization.AppStrings
import com.example.core.media.AudioPlaybackUiState
import com.example.core.media.CustomDurationUnit
import com.example.core.media.DisappearingMediaEvaluator
import com.example.core.media.DisappearingMediaPresets
import com.example.core.media.MediaDownloadState
import com.example.core.media.MediaStoreDownloadHelper
import com.example.core.media.MeroAudioPlayerController
import com.example.core.media.TrustedClock
import com.example.core.util.LocationServiceHelper
import com.example.core.util.MediaFormatters
import com.example.core.util.MediaHelper
import com.example.core.util.PreparedMediaResult
import com.example.core.util.PreparedMediaUpload
import com.example.core.util.RecordedVoiceNote
import com.example.core.util.VoiceNoteRecorder
import com.example.feature.media.MeroFullscreenPhotoViewer
import com.example.feature.media.MeroVideoPlayerDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ExtractedChatLink(
    val raw: String,
    val normalizedUri: String,
    val displayLabel: String,
    val start: Int,
    val end: Int
)

object ChatLinkHelper {
    private val LINK_REGEX = Regex(
        "(?i)(https?://[^\\s<>\"']+|www\\.[^\\s<>\"']+|mailto:[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}|tel:\\+?[0-9\\-()]{7,18}|(?:[A-Za-z0-9-]+\\.)+(?:com|org|net|edu|gov|np|io|co|me|app|dev|in|uk|info|tv)(?:/[^\\s<>\"']*)?)"
    )

    fun extractLinks(text: String): List<ExtractedChatLink> {
        if (text.isBlank()) return emptyList()
        return LINK_REGEX.findAll(text).mapNotNull { match ->
            var raw = match.value
            var end = match.range.last + 1
            while (raw.isNotEmpty() && raw.last() in charArrayOf('.', ',', '!', '?', ';', ':', ')', ']', '}')) {
                raw = raw.dropLast(1)
                end -= 1
            }
            if (raw.length < 4) return@mapNotNull null
            val lower = raw.lowercase()
            val normalized = when {
                lower.startsWith("http://") || lower.startsWith("https://") -> raw
                lower.startsWith("mailto:") || lower.startsWith("tel:") -> raw
                else -> "https://$raw"
            }
            val label = when {
                lower.startsWith("mailto:") -> raw.removePrefix("mailto:")
                lower.startsWith("tel:") -> raw.removePrefix("tel:")
                else -> raw.removePrefix("https://").removePrefix("http://").removePrefix("www.").take(36)
            }
            ExtractedChatLink(
                raw = raw,
                normalizedUri = normalized,
                displayLabel = label,
                start = match.range.first,
                end = end
            )
        }.toList()
    }

    fun openLinkSafely(context: Context, uriString: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun quickRepliesFor(gender: String, isNepali: Boolean): List<String> {
        val isMale = gender.equals("Male", ignoreCase = true)
        val isFemale = gender.equals("Female", ignoreCase = true)
        return when {
            isMale && isNepali -> listOf(
                "नमस्ते! आज तपाईंको दिन कस्तो बित्दैछ? 😊",
                "तपाईंलाई कस्तो नेपाली खाना र चिया मन पर्छ? ☕",
                "कुनै मनपर्ने यात्रा वा सम्पदा स्थल बताउनुहोस् न 🏔️",
                "तपाईंको प्रोफाइल र रुचिहरू निकै प्रेरक लाग्यो ✨"
            )
            isMale -> listOf(
                "Namaste! How is your day going today? 😊",
                "What's your favorite local cafe or hangout spot? ☕",
                "Loved your interests — what hobbies keep you inspired? ✨",
                "Do you enjoy mountain views or cultural walks more? 🏔️"
            )
            isFemale && isNepali -> listOf(
                "नमस्ते! सुरुमा आत्मीय र सभ्य चिनजान गरौँ न 🌸",
                "तपाईंको खाली समयमा सबैभन्दा मनपर्ने काम के हो? ✨",
                "मलाई पनि शान्त वातावरण र चिया गफ निकै मन पर्छ ☕",
                "नेपालको कुन ठाउँ घुम्न तपाईंलाई विशेष मन पर्छ? 🏔️"
            )
            isFemale -> listOf(
                "Namaste! Let's start with getting to know each other's interests 🌸",
                "What kind of music, books, or weekend activities do you enjoy? ✨",
                "Always appreciate kind and respectful conversation ☕",
                "Which peaceful spot in Nepal feels closest to your heart? 🏔️"
            )
            isNepali -> listOf(
                "नमस्ते! आत्मीय चिनजान गरौँ न 😊",
                "तपाईंको रुचि र दिनचर्या कस्तो छ? ✨",
                "चिया गफ र संस्कृतिको बारेमा कुरा गरौँ न ☕"
            )
            else -> listOf(
                "Namaste! Nice connecting with you 😊",
                "What interests are you most passionate about? ✨",
                "Always happy to chat about Nepal, food & travel ☕"
            )
        }
    }
}

@Composable
fun ChatScreen(
    currentUid: String,
    language: AppLanguage,
    conversationFlow: Flow<Conversation?>,
    messagesFlow: Flow<List<ChatMessage>>,
    rawMessagesFlow: Flow<List<ChatMessage>> = messagesFlow,
    onBack: () -> Unit,
    onViewPartnerProfile: (String) -> Unit,
    onSendText: (Conversation, String) -> Unit,
    onSendPreparedMedia: (
        Conversation,
        String,
        PreparedMediaUpload,
        (Float) -> Unit,
        () -> Unit,
        (String) -> Unit
    ) -> Unit = { _, _, _, _, onDone, _ -> onDone() },
    onSendVoice: (Conversation, RecordedVoiceNote) -> Unit,
    onDeleteMessage: (Conversation, ChatMessage) -> Unit,
    onPurgeExpiredMessages: (String, List<ChatMessage>) -> Unit = { _, _ -> },
    onToggleMute: (Conversation) -> Unit,
    onBlockPartner: (String) -> Unit,
    onReportPartner: (String) -> Unit,
    onShowError: (String) -> Unit,
    meetupInvites: List<MeetupInvitation> = emptyList(),
    observePartnerProfile: ((String) -> Flow<PublicProfile?>)? = null,
    onStartAudioCall: (Conversation) -> Unit = {},
    onOpenTogetherMemories: (Conversation) -> Unit = {},
    onRespondMeetupInvite: (String, Boolean) -> Unit = { _, _ -> },
    myGender: String = "",
    hapticEnabled: Boolean = true,
    activeDisappearingDurationSec: Long = 0L,
    onOpenDisappearingSettings: () -> Unit = {},
    hasFixedMatch: Boolean = false,
    scheduledMessages: List<ScheduledMessage> = emptyList(),
    onScheduleMessage: (Conversation, String, Long, String, () -> Unit) -> Unit = { _, _, _, _, onDone -> onDone() },
    onScheduleMediaMessage: (
        Conversation,
        String,
        String,
        PreparedMediaUpload?,
        RecordedVoiceNote?,
        Long,
        String,
        () -> Unit
    ) -> Unit = { conv, type, caption, _, _, targetMs, label, onDone ->
        if (type == "TEXT") onScheduleMessage(conv, caption, targetMs, label, onDone) else onDone()
    },
    onUpdateScheduledMessage: (ScheduledMessage, String, Long, String, () -> Unit) -> Unit = { _, _, _, _, onDone -> onDone() },
    onCancelScheduledMessage: (String) -> Unit = {},
    onUnmatchPartner: (Conversation, String) -> Unit = { _, _ -> }
) {
    BackHandler(onBack = onBack)

    val colors = LocalMeroColors.current
    val s = AppStrings.forLanguage(language)
    val isNe = language == AppLanguage.NEPALI
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val conversation by conversationFlow.collectAsStateWithLifecycle(initialValue = null)
    val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val rawMessages by rawMessagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    var draft by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var liveAmp by remember { mutableIntStateOf(20) }
    var recordedDraft by remember { mutableStateOf<RecordedVoiceNote?>(null) }
    var deleteConfirmTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var editingScheduledTarget by remember { mutableStateOf<ScheduledMessage?>(null) }
    var showUnmatchConfirm by remember { mutableStateOf(false) }
    var nowTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var pendingPreparedImage by remember { mutableStateOf<PreparedMediaUpload?>(null) }
    var isProcessingChatImage by remember { mutableStateOf(false) }
    var chatImageError by remember { mutableStateOf<String?>(null) }
    var lastFailedChatImageUri by remember { mutableStateOf<Uri?>(null) }

    var pendingPreparedVideo by remember { mutableStateOf<PreparedMediaUpload?>(null) }
    var isProcessingChatVideo by remember { mutableStateOf(false) }
    var chatVideoError by remember { mutableStateOf<String?>(null) }
    var lastFailedChatVideoUri by remember { mutableStateOf<Uri?>(null) }

    var pendingPreparedDocument by remember { mutableStateOf<PreparedMediaUpload?>(null) }
    var isProcessingChatDocument by remember { mutableStateOf(false) }
    var chatDocumentError by remember { mutableStateOf<String?>(null) }
    var lastFailedChatDocumentUri by remember { mutableStateOf<Uri?>(null) }

    var pendingPreparedSticker by remember { mutableStateOf<PreparedMediaUpload?>(null) }
    var isProcessingChatSticker by remember { mutableStateOf(false) }
    var chatStickerError by remember { mutableStateOf<String?>(null) }
    var lastFailedChatStickerUri by remember { mutableStateOf<Uri?>(null) }

    var isUploadingMedia by remember { mutableStateOf(false) }
    var uploadProgressFraction by remember { mutableFloatStateOf(0f) }

    var activeVideoToPlay by remember { mutableStateOf<ChatMessage?>(null) }
    var activePhotoToView by remember { mutableStateOf<ChatMessage?>(null) }
    var downloadStates by remember { mutableStateOf<Map<String, MediaDownloadState>>(emptyMap()) }

    val recorder = remember { VoiceNoteRecorder(context) }
    val audioController = remember { MeroAudioPlayerController(context) }
    val audioState by audioController.state.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        audioController.connect()
        onDispose {
            recorder.cancel()
            audioController.disconnectController(keepServicePlaying = true)
            runCatching { pendingPreparedImage?.stagedFile?.delete() }
            runCatching { pendingPreparedVideo?.stagedFile?.delete() }
            runCatching { pendingPreparedDocument?.stagedFile?.delete() }
            runCatching { pendingPreparedSticker?.stagedFile?.delete() }
            runCatching { recordedDraft?.audioFile?.delete() }
        }
    }

    LaunchedEffect(isRecording) {
        while (isRecording) {
            liveAmp = recorder.pollAmplitude()
            delay(150L)
        }
    }

    // Monitor disappearing media countdowns & automatically purge expired items offline or online
    var trustedNowMs by remember { mutableLongStateOf(TrustedClock.currentTrustedTimeMs()) }
    val hasAnyExpiring = remember(messages, rawMessages) {
        messages.any { it.expiresAt != null || it.disappearingDurationSec > 0L || it.expired } ||
            rawMessages.any { it.expiresAt != null || it.disappearingDurationSec > 0L || it.expired }
    }
    LaunchedEffect(hasAnyExpiring, conversation?.id, rawMessages) {
        val convId = conversation?.id ?: return@LaunchedEffect
        val checkAndPurge = {
            val now = TrustedClock.currentTrustedTimeMs()
            trustedNowMs = now
            val expiredNow = rawMessages.filter { msg ->
                val expMs = DisappearingMediaEvaluator.computeExpiresAtMs(msg)
                msg.expired || (expMs != null && now >= expMs)
            }
            if (expiredNow.isNotEmpty()) {
                val activePlaying = audioState.activeMessageId
                if (activePlaying != null && expiredNow.any { it.id == activePlaying }) {
                    audioController.stop()
                }
                if (activeVideoToPlay != null && expiredNow.any { it.id == activeVideoToPlay?.id }) {
                    activeVideoToPlay = null
                }
                if (activePhotoToView != null && expiredNow.any { it.id == activePhotoToView?.id }) {
                    activePhotoToView = null
                }
                onPurgeExpiredMessages(convId, expiredNow)
            }
        }
        checkAndPurge()
        if (hasAnyExpiring) {
            while (true) {
                delay(1000L)
                checkAndPurge()
            }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun startMediaDownload(message: ChatMessage) {
        if (downloadStates[message.id] is MediaDownloadState.Progress) return
        MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
        scope.launch {
            downloadStates = downloadStates + (message.id to MediaDownloadState.Progress(0.05f))
            val result = MediaStoreDownloadHelper.saveMessageMediaToDevice(
                context = context,
                message = message,
                conversationIdHint = conversation?.id.orEmpty()
            ) { frac ->
                downloadStates = downloadStates + (message.id to MediaDownloadState.Progress(frac))
            }
            downloadStates = downloadStates + (message.id to result)
            when (result) {
                is MediaDownloadState.Saved -> {
                    val msg = if (isNe) {
                        "${result.folderLabel} मा सेभ गरियो!"
                    } else {
                        "Saved to ${result.folderLabel}!"
                    }
                    onShowError(msg)
                }
                is MediaDownloadState.Error -> {
                    onShowError(if (isNe) result.messageNe else result.messageEn)
                }
                else -> Unit
            }
        }
    }

    fun handleChatImageUri(uri: Uri) {
        scope.launch {
            isProcessingChatImage = true
            chatImageError = null
            lastFailedChatImageUri = null
            when (val res = MediaHelper.prepareChatImageForUpload(context, uri, hd = true)) {
                is PreparedMediaResult.Success -> {
                    runCatching { pendingPreparedImage?.stagedFile?.delete() }
                    pendingPreparedImage = res.media
                }
                is PreparedMediaResult.Error -> {
                    lastFailedChatImageUri = uri
                    chatImageError = if (isNe) res.messageNe else res.messageEn
                }
            }
            isProcessingChatImage = false
        }
    }

    fun handleChatVideoUri(uri: Uri) {
        scope.launch {
            isProcessingChatVideo = true
            chatVideoError = null
            lastFailedChatVideoUri = null
            when (val res = MediaHelper.prepareChatVideoForUpload(context, uri)) {
                is PreparedMediaResult.Success -> {
                    runCatching { pendingPreparedVideo?.stagedFile?.delete() }
                    pendingPreparedVideo = res.media
                }
                is PreparedMediaResult.Error -> {
                    lastFailedChatVideoUri = uri
                    chatVideoError = if (isNe) res.messageNe else res.messageEn
                }
            }
            isProcessingChatVideo = false
        }
    }

    fun handleChatDocumentUri(uri: Uri) {
        scope.launch {
            isProcessingChatDocument = true
            chatDocumentError = null
            lastFailedChatDocumentUri = null
            when (val res = MediaHelper.prepareChatDocumentForUpload(context, uri)) {
                is PreparedMediaResult.Success -> {
                    runCatching { pendingPreparedDocument?.stagedFile?.delete() }
                    pendingPreparedDocument = res.media
                }
                is PreparedMediaResult.Error -> {
                    lastFailedChatDocumentUri = uri
                    chatDocumentError = if (isNe) res.messageNe else res.messageEn
                }
            }
            isProcessingChatDocument = false
        }
    }

    fun handleChatStickerUri(uri: Uri) {
        scope.launch {
            isProcessingChatSticker = true
            chatStickerError = null
            lastFailedChatStickerUri = null
            when (val res = MediaHelper.prepareChatStickerForUpload(context, uri)) {
                is PreparedMediaResult.Success -> {
                    runCatching { pendingPreparedSticker?.stagedFile?.delete() }
                    pendingPreparedSticker = res.media
                }
                is PreparedMediaResult.Error -> {
                    lastFailedChatStickerUri = uri
                    val msg = if (isNe) res.messageNe else res.messageEn
                    chatStickerError = msg
                    onShowError(msg)
                }
            }
            isProcessingChatSticker = false
        }
    }

    fun openChatDocument(message: ChatMessage, convId: String) {
        MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
        scope.launch {
            val res = MediaStoreDownloadHelper.openDocumentWithViewer(
                context = context,
                message = message,
                conversationIdHint = convId
            )
            if (res.isFailure) {
                onShowError(
                    if (isNe) "यो फाइल खोल्ने एप भेटिएन। कृपया पहिले 'सेभ गर्नुहोस्' थिच्नुहोस्।"
                    else "No viewer app found for this file. Tap Save to store it in Downloads."
                )
            }
        }
    }

    val legacyImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) handleChatImageUri(uri)
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) handleChatImageUri(uri)
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) handleChatVideoUri(uri)
    }

    val videoFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) handleChatVideoUri(uri)
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) handleChatDocumentUri(uri)
    }

    val fallbackDocumentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) handleChatDocumentUri(uri)
    }

    val stickerDocumentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) handleChatStickerUri(uri)
    }

    val stickerVisualPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) handleChatStickerUri(uri)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (recorder.start()) isRecording = true
        } else {
            onShowError(s.micPermissionNeeded)
        }
    }

    val conv = conversation
    val callMicPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            conv?.let(onStartAudioCall)
        } else {
            onShowError(s.micPermissionNeeded)
        }
    }

    val isUserA = conv?.userAId == currentUid
    val partnerUid = if (isUserA) conv?.userBId.orEmpty() else conv?.userAId.orEmpty()
    val partnerName = if (isUserA) conv?.userBName.orEmpty() else conv?.userAName.orEmpty()
    val partnerPhoto = if (isUserA) conv?.userBPhoto.orEmpty() else conv?.userAPhoto.orEmpty()
    val isConversationEnded = conv?.status == "ENDED"

    val pendingScheduled = remember(scheduledMessages, conv?.id) {
        if (conv == null) emptyList()
        else scheduledMessages.filter {
            it.conversationId == conv.id && it.status in setOf("PENDING", "SENDING", "FAILED")
        }.sortedBy { it.scheduledForMs }
    }
    LaunchedEffect(pendingScheduled.size) {
        if (pendingScheduled.isNotEmpty()) {
            while (true) {
                nowTickMs = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    val activeMeetupInvites = remember(meetupInvites, conv?.id) {
        if (conv == null) emptyList()
        else meetupInvites.filter { it.conversationId == conv.id }
    }

    val uiStyle = LocalMeroUiStyle.current
    val dialogContainerColor = if (uiStyle == MeroUiStyle.GLASSMORPHISM) {
        colors.surface.copy(alpha = 0.94f)
    } else {
        colors.surface
    }

    MeroScreenBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            // Chat Header
            MeroSurfacePanel(
                cornerRadius = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = MeroSpacing.sm)
            ) {
                MeroIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = s.back,
                    onClick = onBack,
                    testTag = "chat_back_button"
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(MeroRadius.small))
                        .clickable(enabled = partnerUid.isNotBlank()) { onViewPartnerProfile(partnerUid) }
                        .padding(vertical = MeroSpacing.xs)
                ) {
                    val partnerProfileState = remember(partnerUid, observePartnerProfile) {
                        if (partnerUid.isNotBlank() && observePartnerProfile != null) {
                            observePartnerProfile(partnerUid)
                        } else null
                    }?.collectAsStateWithLifecycle(initialValue = null)
                    val partnerProfile = partnerProfileState?.value
                    val isPartnerOnline = LocationServiceHelper.isProfileOnline(partnerProfile)
                    val presenceText = if (partnerProfile != null) {
                        LocationServiceHelper.formatPresenceLabel(partnerProfile, isNe)
                    } else ""

                    Box(contentAlignment = Alignment.BottomEnd) {
                        MeroAvatarImage(partnerPhoto, partnerName.ifBlank { "?" }, 40.dp)
                        if (partnerProfile != null) {
                            MeroPresenceDot(
                                isOnline = isPartnerOnline,
                                size = 12.dp,
                                borderColor = colors.surface,
                                modifier = Modifier.testTag("chat_header_presence_dot")
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = partnerName.ifBlank { "..." },
                            style = MeroType.Heading.copy(color = colors.text),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val statusLine = when {
                            isConversationEnded -> s.unmatchActionLabel
                            conv?.status == "MUTED" -> s.chatMutedBadge
                            hasFixedMatch && presenceText.isNotBlank() -> "${s.fixedMatchTitle} · $presenceText"
                            hasFixedMatch -> s.fixedMatchTitle
                            presenceText.isNotBlank() -> presenceText
                            else -> ""
                        }
                        if (statusLine.isNotBlank()) {
                            Text(
                                text = statusLine,
                                style = MeroType.Caption.copy(
                                    color = when {
                                        isConversationEnded -> colors.danger
                                        conv?.status != "MUTED" && isPartnerOnline -> colors.success
                                        hasFixedMatch -> colors.primary
                                        else -> colors.textMuted
                                    },
                                    fontWeight = if ((conv?.status != "MUTED" && isPartnerOnline) || hasFixedMatch) FontWeight.Medium else FontWeight.Normal
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (conv != null && !isConversationEnded) {
                    MeroIconButton(
                        icon = Icons.Filled.Collections,
                        contentDescription = if (isNe) "साझा सम्झनाहरू" else "Together Memories",
                        tint = colors.primary,
                        onClick = { onOpenTogetherMemories(conv) },
                        testTag = "chat_memories_button"
                    )
                    MeroIconButton(
                        icon = Icons.Filled.Call,
                        contentDescription = if (isNe) "अडियो कल" else "Audio Call",
                        tint = colors.primary,
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                onStartAudioCall(conv)
                            } else {
                                callMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        testTag = "chat_audio_call_button"
                    )
                }
                Box {
                    MeroIconButton(
                        icon = Icons.Filled.MoreVert,
                        contentDescription = s.settings,
                        onClick = { menuExpanded = true },
                        testTag = "chat_menu_button"
                    )
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        if (partnerUid.isNotBlank()) {
                            DropdownMenuItem(
                                text = { Text(s.viewProfile, style = MeroType.Body) },
                                onClick = { menuExpanded = false; onViewPartnerProfile(partnerUid) }
                            )
                        }
                        if (conv != null) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isNe) "साझा सम्झनाहरू 🌸" else "Together Memories 🌸",
                                        style = MeroType.Body
                                    )
                                },
                                onClick = { menuExpanded = false; onOpenTogetherMemories(conv) }
                            )
                            DropdownMenuItem(
                                text = {
                                    val timerDesc = DisappearingMediaPresets.formatDurationLabel(activeDisappearingDurationSec, isNe)
                                    Text(
                                        text = "${s.disappearingMediaLabel}: $timerDesc",
                                        style = MeroType.Body
                                    )
                                },
                                onClick = { menuExpanded = false; onOpenDisappearingSettings() }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (conv.status == "MUTED") s.unmuteChat else s.muteChat,
                                        style = MeroType.Body
                                    )
                                },
                                onClick = { menuExpanded = false; onToggleMute(conv) }
                            )
                        }
                        if (partnerUid.isNotBlank()) {
                            if (conv != null && !isConversationEnded) {
                                DropdownMenuItem(
                                    text = { Text(s.unmatchActionLabel, style = MeroType.Body.copy(color = colors.danger)) },
                                    onClick = { menuExpanded = false; showUnmatchConfirm = true },
                                    modifier = Modifier.testTag("chat_menu_unmatch")
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(s.reportUser, style = MeroType.Body) },
                                onClick = { menuExpanded = false; onReportPartner(partnerUid) }
                            )
                            DropdownMenuItem(
                                text = { Text(s.blockUser, style = MeroType.Body.copy(color = colors.danger)) },
                                onClick = { menuExpanded = false; onBlockPartner(partnerUid) }
                            )
                        }
                    }
                }
            }
        }

        // Active Disappearing Media Banner when timer is configured
        if (activeDisappearingDurationSec > 0L) {
            val timerLabel = DisappearingMediaPresets.formatDurationLabel(activeDisappearingDurationSec, isNe)
            Surface(
                color = colors.surface2,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDisappearingSettings)
                    .testTag("chat_disappearing_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isNe) {
                            "स्वतः हट्ने मिडिया: $timerLabel (पठाइएका फोटो/भिडियो)"
                        } else {
                            "Disappearing media active: $timerLabel for shared photos & videos"
                        },
                        style = MeroType.Caption.copy(color = colors.primary, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Virtual Meetup Invitations Banner inside Chat
        activeMeetupInvites.take(1).forEach { invite ->
            Surface(
                shape = RoundedCornerShape(MeroRadius.small),
                color = colors.surface2,
                border = BorderStroke(1.dp, colors.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.xs)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                    modifier = Modifier.padding(MeroSpacing.md)
                ) {
                    Text(
                        text = "📅 ${invite.planTitle} (${invite.status})",
                        style = MeroType.Body.copy(color = colors.primary, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${invite.proposedDateLabel} · ${invite.city} · NPR ${invite.estimatedBudgetNpr}",
                        style = MeroType.Caption.copy(color = colors.text)
                    )
                    if (invite.stopsPreview.isNotEmpty()) {
                        Text(
                            text = invite.stopsPreview.joinToString(" → "),
                            style = MeroType.Caption.copy(color = colors.textMuted)
                        )
                    }
                    if (invite.recipientUid == currentUid && invite.status == "PENDING") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MeroButton(
                                text = if (isNe) "स्वीकार्नुहोस्" else "Accept Meetup",
                                onClick = { onRespondMeetupInvite(invite.id, true) },
                                modifier = Modifier.weight(1f),
                                testTag = "accept_meetup_${invite.id}"
                            )
                            MeroSecondaryButton(
                                text = if (isNe) "अस्वीकार" else "Decline",
                                isDanger = true,
                                onClick = { onRespondMeetupInvite(invite.id, false) },
                                modifier = Modifier.weight(1f),
                                testTag = "decline_meetup_${invite.id}"
                            )
                        }
                    }
                }
            }
        }

        // Message stream
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(MeroSpacing.lg)
                ) {
                    MeroEmptyState(
                        icon = Icons.AutoMirrored.Filled.Send,
                        title = partnerName.ifBlank { s.appName },
                        body = s.emptyMessages
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(MeroSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(MeroSpacing.md),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("chat_messages_list")
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val isMe = msg.senderUid == currentUid
                        MessageBubble(
                            message = msg,
                            conversationId = conv?.id.orEmpty(),
                            isMe = isMe,
                            isNepali = isNe,
                            trustedNowMs = trustedNowMs,
                            audioState = audioState,
                            downloadState = downloadStates[msg.id] ?: MediaDownloadState.Idle,
                            deleteLabel = s.deleteMessageLabel,
                            saveLabel = s.downloadSaveLabel,
                            savedLabel = s.savedToDeviceLabel,
                            openDocLabel = s.openDocumentLabel,
                            stickerLabel = s.stickerLabel,
                            onToggleVoicePlay = {
                                MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                                val label = if (isMe) {
                                    if (isNe) "तपाईंको आवाज सन्देश" else "Your Voice Note"
                                } else {
                                    if (isNe) "$partnerName को आवाज" else "Voice from $partnerName"
                                }
                                audioController.togglePlayPause(msg, title = label)
                            },
                            onSeekVoice = { targetMs ->
                                audioController.seekTo(msg.id, targetMs)
                            },
                            onCycleVoiceSpeed = {
                                MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                                audioController.cyclePlaybackSpeed()
                            },
                            onOpenPhoto = {
                                MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                                activePhotoToView = msg
                            },
                            onOpenVideo = {
                                MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                                if (audioState.isPlaying) audioController.stop()
                                activeVideoToPlay = msg
                            },
                            onOpenDocument = { openChatDocument(msg, conv?.id.orEmpty()) },
                            onDownloadMedia = { startMediaDownload(msg) },
                            onRequestDelete = if (isMe) {
                                { deleteConfirmTarget = msg }
                            } else null
                        )
                    }
                }
            }
        }

        // Upload progress indicator bar
        if (isUploadingMedia) {
            Surface(
                shape = RoundedCornerShape(MeroRadius.card),
                color = colors.surface2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.xs)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                    modifier = Modifier.padding(MeroSpacing.md)
                ) {
                    Text(
                        text = if (isNe) {
                            "HD मिडिया अपलोड हुँदैछ... (${(uploadProgressFraction * 100).toInt()}%)"
                        } else {
                            "Uploading original HD media... (${(uploadProgressFraction * 100).toInt()}%)"
                        },
                        style = MeroType.Caption.copy(color = colors.primary, fontWeight = FontWeight.Bold)
                    )
                    LinearProgressIndicator(
                        progress = { uploadProgressFraction.coerceIn(0.02f, 1f) },
                        color = colors.primary,
                        trackColor = colors.border,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Voice preview bar if recorded
        if (recordedDraft != null || isRecording) {
            Surface(
                shape = RoundedCornerShape(MeroRadius.card),
                color = colors.surface2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.xs)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                    modifier = Modifier.padding(horizontal = MeroSpacing.md, vertical = MeroSpacing.sm)
                ) {
                    Text(
                        text = if (isRecording) {
                            "${s.recordingVoice} (${liveAmp}%)"
                        } else {
                            val durLabel = MediaFormatters.formatDuration(
                                recordedDraft?.durationMs ?: ((recordedDraft?.durationSec ?: 1) * 1000L)
                            )
                            "${s.voicePreviewReady} ($durLabel)"
                        },
                        style = MeroType.Caption.copy(color = colors.text, fontWeight = FontWeight.Medium),
                        modifier = Modifier.weight(1f)
                    )
                    if (isRecording) {
                        MeroIconButton(
                            icon = Icons.Filled.Stop,
                            contentDescription = "Stop",
                            tint = colors.danger,
                            onClick = {
                                isRecording = false
                                recordedDraft = recorder.stopAndEncode()
                            },
                            testTag = "voice_stop_button"
                        )
                    } else {
                        MeroIconButton(
                            icon = Icons.Filled.Close,
                            contentDescription = s.cancel,
                            onClick = {
                                runCatching { recordedDraft?.audioFile?.delete() }
                                recordedDraft = null
                            },
                            testTag = "voice_discard_button"
                        )
                        if (conv != null && recordedDraft != null) {
                            MeroIconButton(
                                icon = Icons.AutoMirrored.Filled.Send,
                                contentDescription = s.send,
                                tint = colors.primary,
                                onClick = {
                                    val note = recordedDraft
                                    recordedDraft = null
                                    if (note != null) onSendVoice(conv, note)
                                },
                                testTag = "voice_send_button"
                            )
                        }
                    }
                }
            }
        }

        if (isProcessingChatImage || isProcessingChatVideo || isProcessingChatDocument || isProcessingChatSticker) {
            Surface(
                shape = RoundedCornerShape(MeroRadius.card),
                color = colors.surface2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.xs)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                    modifier = Modifier.padding(MeroSpacing.md)
                ) {
                    CircularProgressIndicator(
                        color = colors.primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when {
                            isProcessingChatVideo -> if (isNe) "HD भिडियो तयार हुँदैछ..." else "Preparing original HD video preview..."
                            isProcessingChatDocument -> if (isNe) "कागजात / फाइल तयार हुँदैछ..." else "Preparing document to send..."
                            isProcessingChatSticker -> if (isNe) "स्टिकर जाँच हुँदैछ..." else "Validating sticker transparency & dimensions..."
                            else -> if (isNe) "HD तस्बिर तयार हुँदैछ..." else "Preparing original HD photo preview..."
                        },
                        style = MeroType.Caption.copy(color = colors.primary, fontWeight = FontWeight.Medium)
                    )
                }
            }
        }

        if (chatImageError != null) {
            Surface(
                shape = RoundedCornerShape(MeroRadius.card),
                color = colors.surface2,
                border = BorderStroke(1.dp, colors.danger),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.xs)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                    modifier = Modifier.padding(MeroSpacing.md)
                ) {
                    Text(
                        text = chatImageError.orEmpty(),
                        style = MeroType.Caption.copy(color = colors.danger),
                        modifier = Modifier.weight(1f)
                    )
                    if (lastFailedChatImageUri != null) {
                        MeroSecondaryButton(
                            text = s.retry,
                            onClick = {
                                val retryUri = lastFailedChatImageUri
                                if (retryUri != null) handleChatImageUri(retryUri)
                            },
                            testTag = "chat_retry_image_button"
                        )
                    }
                }
            }
        }

        if (chatVideoError != null) {
            Surface(
                shape = RoundedCornerShape(MeroRadius.card),
                color = colors.surface2,
                border = BorderStroke(1.dp, colors.danger),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.xs)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                    modifier = Modifier.padding(MeroSpacing.md)
                ) {
                    Text(
                        text = chatVideoError.orEmpty(),
                        style = MeroType.Caption.copy(color = colors.danger),
                        modifier = Modifier.weight(1f)
                    )
                    if (lastFailedChatVideoUri != null) {
                        MeroSecondaryButton(
                            text = s.retry,
                            onClick = {
                                val retryUri = lastFailedChatVideoUri
                                if (retryUri != null) handleChatVideoUri(retryUri)
                            },
                            testTag = "chat_retry_video_button"
                        )
                    }
                }
            }
        }

        if (chatDocumentError != null) {
            Surface(
                shape = RoundedCornerShape(MeroRadius.card),
                color = colors.surface2,
                border = BorderStroke(1.dp, colors.danger),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.xs)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                    modifier = Modifier.padding(MeroSpacing.md)
                ) {
                    Text(
                        text = chatDocumentError.orEmpty(),
                        style = MeroType.Caption.copy(color = colors.danger),
                        modifier = Modifier.weight(1f)
                    )
                    if (lastFailedChatDocumentUri != null) {
                        MeroSecondaryButton(
                            text = s.retry,
                            onClick = {
                                val retryUri = lastFailedChatDocumentUri
                                if (retryUri != null) handleChatDocumentUri(retryUri)
                            },
                            testTag = "chat_retry_document_button"
                        )
                    }
                }
            }
        }

        val previewImg = pendingPreparedImage
        if (previewImg != null && conv != null && !isUploadingMedia) {
            Surface(
                shape = RoundedCornerShape(MeroRadius.card),
                color = colors.surface2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.xs)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                    modifier = Modifier.padding(MeroSpacing.md)
                ) {
                    val sizeKb = (previewImg.sizeBytes / 1024L).coerceAtLeast(1L)
                    Text(
                        text = if (isNe) {
                            "✨ मूल HD तस्बिर तयार (${previewImg.width}×${previewImg.height} · ${sizeKb} KB)"
                        } else {
                            "✨ Original HD Photo (${previewImg.width}×${previewImg.height} · ${sizeKb} KB)"
                        },
                        style = MeroType.Caption.copy(color = colors.primary, fontWeight = FontWeight.Bold)
                    )
                    MeroMediaPreviewImage(
                        mediaData = previewImg.thumbnailDataUri.ifBlank { previewImg.inlineFallbackDataUri },
                        naturalWidth = previewImg.width,
                        naturalHeight = previewImg.height,
                        contentDescription = "Photo preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(MeroRadius.small))
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MeroSecondaryButton(
                            text = s.cancel,
                            onClick = {
                                runCatching { previewImg.stagedFile.delete() }
                                pendingPreparedImage = null
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "chat_discard_image_preview"
                        )
                        MeroButton(
                            text = s.send,
                            onClick = {
                                MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                                pendingPreparedImage = null
                                isUploadingMedia = true
                                uploadProgressFraction = 0.05f
                                onSendPreparedMedia(
                                    conv,
                                    "IMAGE",
                                    previewImg,
                                    { frac -> uploadProgressFraction = frac },
                                    { isUploadingMedia = false },
                                    { err ->
                                        isUploadingMedia = false
                                        chatImageError = err
                                    }
                                )
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "chat_confirm_send_image"
                        )
                    }
                }
            }
        }

        val previewVid = pendingPreparedVideo
        if (previewVid != null && conv != null && !isUploadingMedia) {
            Surface(
                shape = RoundedCornerShape(MeroRadius.card),
                color = colors.surface2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.xs)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                    modifier = Modifier.padding(MeroSpacing.md)
                ) {
                    val durLabel = MediaFormatters.formatDuration(previewVid.durationMs)
                    val mbOrKb = if (previewVid.sizeBytes >= 1024L * 1024L) {
                        String.format(Locale.US, "%.1f MB", previewVid.sizeBytes / (1024f * 1024f))
                    } else {
                        "${(previewVid.sizeBytes / 1024L).coerceAtLeast(1L)} KB"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isNe) {
                                "🎬 HD भिडियो तयार ($durLabel · $mbOrKb)"
                            } else {
                                "🎬 Original Video Ready ($durLabel · $mbOrKb)"
                            },
                            style = MeroType.Caption.copy(color = colors.primary, fontWeight = FontWeight.Bold)
                        )
                    }
                    if (previewVid.thumbnailDataUri.isNotBlank()) {
                        MeroMediaPreviewImage(
                            mediaData = previewVid.thumbnailDataUri,
                            naturalWidth = previewVid.width,
                            naturalHeight = previewVid.height,
                            contentDescription = "Video thumbnail preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(MeroRadius.small))
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MeroSecondaryButton(
                            text = s.cancel,
                            onClick = {
                                runCatching { previewVid.stagedFile.delete() }
                                pendingPreparedVideo = null
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "chat_discard_video_preview"
                        )
                        MeroButton(
                            text = s.send,
                            onClick = {
                                MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                                pendingPreparedVideo = null
                                isUploadingMedia = true
                                uploadProgressFraction = 0.05f
                                onSendPreparedMedia(
                                    conv,
                                    "VIDEO",
                                    previewVid,
                                    { frac -> uploadProgressFraction = frac },
                                    { isUploadingMedia = false },
                                    { err ->
                                        isUploadingMedia = false
                                        chatVideoError = err
                                    }
                                )
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "chat_confirm_send_video"
                        )
                    }
                }
            }
        }

        val previewDoc = pendingPreparedDocument
        if (previewDoc != null && conv != null && !isUploadingMedia) {
            Surface(
                shape = RoundedCornerShape(MeroRadius.card),
                color = colors.surface2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.xs)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                    modifier = Modifier.padding(MeroSpacing.md)
                ) {
                    val docExt = previewDoc.fileName.substringAfterLast('.', "FILE").uppercase().take(6)
                    val docSizeLabel = MediaFormatters.formatFileSize(previewDoc.sizeBytes)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(MeroRadius.small),
                            color = colors.primary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text(
                                    text = docExt,
                                    style = MeroType.Caption.copy(color = colors.onPrimary, fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = previewDoc.fileName,
                                style = MeroType.Body.copy(color = colors.text, fontWeight = FontWeight.Medium),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$docSizeLabel · ${previewDoc.mimeType.substringAfterLast('/').uppercase()}",
                                style = MeroType.Caption.copy(color = colors.textMuted),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MeroSecondaryButton(
                            text = s.cancel,
                            onClick = {
                                runCatching { previewDoc.stagedFile.delete() }
                                pendingPreparedDocument = null
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "chat_discard_document_preview"
                        )
                        MeroButton(
                            text = s.send,
                            onClick = {
                                MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                                pendingPreparedDocument = null
                                isUploadingMedia = true
                                uploadProgressFraction = 0.05f
                                onSendPreparedMedia(
                                    conv,
                                    "DOCUMENT",
                                    previewDoc,
                                    { frac -> uploadProgressFraction = frac },
                                    { isUploadingMedia = false },
                                    { err ->
                                        isUploadingMedia = false
                                        chatDocumentError = err
                                    }
                                )
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "chat_confirm_send_document"
                        )
                    }
                }
            }
        }

        if (chatStickerError != null) {
            Surface(
                shape = RoundedCornerShape(MeroRadius.card),
                color = colors.surface2,
                border = BorderStroke(1.dp, colors.danger),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.xs)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                    modifier = Modifier.padding(MeroSpacing.md)
                ) {
                    Text(
                        text = chatStickerError.orEmpty(),
                        style = MeroType.Caption.copy(color = colors.danger),
                        modifier = Modifier.weight(1f)
                    )
                    MeroSecondaryButton(
                        text = s.cancel,
                        onClick = { chatStickerError = null },
                        testTag = "chat_dismiss_sticker_error"
                    )
                }
            }
        }

        val previewSticker = pendingPreparedSticker
        if (previewSticker != null && conv != null && !isUploadingMedia) {
            Surface(
                shape = RoundedCornerShape(MeroRadius.card),
                color = colors.surface2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.xs)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(MeroSpacing.md)
                ) {
                    Text(
                        text = "✨ ${s.stickerLabel} (${previewSticker.width}×${previewSticker.height} · ${previewSticker.mimeType.substringAfterLast('/').uppercase()})",
                        style = MeroType.Caption.copy(color = colors.primary, fontWeight = FontWeight.Bold)
                    )
                    MeroStickerImage(
                        message = ChatMessage(
                            id = "preview_sticker_${previewSticker.stagedFile.name}",
                            type = "STICKER",
                            mediaData = previewSticker.inlineFallbackDataUri,
                            mediaMimeType = previewSticker.mimeType,
                            mediaWidth = previewSticker.width,
                            mediaHeight = previewSticker.height
                        ),
                        conversationId = conv.id,
                        contentDescription = s.stickerLabel,
                        modifier = Modifier.testTag("chat_sticker_preview")
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MeroSecondaryButton(
                            text = s.cancel,
                            onClick = {
                                runCatching { previewSticker.stagedFile.delete() }
                                pendingPreparedSticker = null
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "chat_discard_sticker_preview"
                        )
                        MeroButton(
                            text = s.send,
                            onClick = {
                                MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                                pendingPreparedSticker = null
                                isUploadingMedia = true
                                uploadProgressFraction = 0.05f
                                onSendPreparedMedia(
                                    conv,
                                    "STICKER",
                                    previewSticker,
                                    { frac -> uploadProgressFraction = frac },
                                    { isUploadingMedia = false },
                                    { err ->
                                        isUploadingMedia = false
                                        chatStickerError = err
                                    }
                                )
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "chat_confirm_send_sticker"
                        )
                    }
                }
            }
        }

        // Gender-Aware Quick Replies & HD Media/Sticker/Document Strip
        val quickReplies = remember(myGender, isNe) {
            ChatLinkHelper.quickRepliesFor(myGender, isNe)
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.xs)
        ) {
            MeroChip(
                label = "✨ ${s.sendStickerLabel}",
                selected = false,
                leadingIcon = Icons.Filled.AutoAwesome,
                onClick = {
                    MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                    runCatching {
                        stickerDocumentPicker.launch(MediaHelper.SUPPORTED_STICKER_MIMES)
                    }.onFailure {
                        stickerVisualPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                },
                testTag = "chat_sticker_button"
            )
            MeroChip(
                label = "🎬 ${s.sendVideoLabel}",
                selected = false,
                leadingIcon = Icons.Filled.Videocam,
                onClick = {
                    MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                    runCatching {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    }.onFailure {
                        videoFolderPicker.launch(MediaHelper.SUPPORTED_VIDEO_MIMES)
                    }
                },
                testTag = "chat_pick_video_chip"
            )
            MeroChip(
                label = "📄 ${s.sendDocumentLabel}",
                selected = false,
                leadingIcon = Icons.Filled.FolderOpen,
                onClick = {
                    MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                    runCatching {
                        documentPicker.launch(MediaHelper.SUPPORTED_DOCUMENT_MIMES)
                    }.onFailure {
                        fallbackDocumentPicker.launch("*/*")
                    }
                },
                testTag = "chat_pick_document_chip"
            )
            quickReplies.forEachIndexed { idx, suggestion ->
                MeroChip(
                    label = suggestion,
                    selected = false,
                    onClick = {
                        MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                        draft = suggestion
                    },
                    testTag = "chat_quick_reply_$idx"
                )
            }
        }

        if (pendingScheduled.isNotEmpty() && conv != null && !isConversationEnded) {
            MeroSurfacePanel(
                cornerRadius = MeroRadius.card,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.xs)
                    .testTag("chat_scheduled_queue")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                    modifier = Modifier.padding(MeroSpacing.md)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${s.scheduledQueueHeader} (${pendingScheduled.size})",
                            style = MeroType.Caption.copy(color = colors.primary, fontWeight = FontWeight.Bold)
                        )
                    }
                    pendingScheduled.take(4).forEach { sched ->
                        val remSec = ((sched.scheduledForMs - nowTickMs) / 1000L).coerceAtLeast(0L)
                        val countdownText = when {
                            sched.status == "SENDING" -> s.scheduleSendingLabel
                            sched.status == "FAILED" -> if (sched.errorMessage.isNotBlank()) sched.errorMessage else s.scheduleRetryingLabel
                            remSec <= 0L && sched.retryCount > 0 -> s.scheduleRetryingLabel
                            remSec <= 0L -> s.scheduleSendingLabel
                            remSec < 60L -> "${remSec}s"
                            remSec < 3600L -> "${remSec / 60L}m ${remSec % 60L}s"
                            else -> SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(sched.scheduledForMs))
                        }
                        val headline = when (sched.type.uppercase()) {
                            "IMAGE" -> if (sched.text.isNotBlank()) "📷 ${sched.text}" else "📷 ${s.sendHdPhotoLabel}"
                            "VIDEO" -> if (sched.text.isNotBlank()) "🎬 ${sched.text}" else "🎬 ${s.sendVideoLabel}"
                            "VOICE" -> "🎤 ${if (isNe) "आवाज सन्देश" else "Voice Note"} (${MediaFormatters.formatDurationSec(sched.audioDurationSec.coerceAtLeast(1))})"
                            else -> sched.text
                        }
                        val subStatusColor = if (sched.status == "FAILED") colors.danger else colors.textMuted
                        Surface(
                            shape = RoundedCornerShape(MeroRadius.small),
                            color = colors.surface2,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = MeroSpacing.sm, vertical = MeroSpacing.xs)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = headline,
                                        style = MeroType.Caption.copy(color = colors.text, fontWeight = FontWeight.Medium),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${sched.delayLabel} · $countdownText",
                                        style = MeroType.Caption.copy(color = subStatusColor),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (sched.status != "SENDING") {
                                    MeroIconButton(
                                        icon = Icons.Filled.Edit,
                                        contentDescription = s.scheduleEditRescheduleLabel,
                                        tint = colors.primary,
                                        onClick = { editingScheduledTarget = sched },
                                        testTag = "edit_scheduled_msg_${sched.id}"
                                    )
                                }
                                MeroIconButton(
                                    icon = Icons.Filled.Close,
                                    contentDescription = s.cancel,
                                    tint = colors.danger,
                                    onClick = { onCancelScheduledMessage(sched.id) },
                                    testTag = "cancel_scheduled_msg_${sched.id}"
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isConversationEnded) {
            Surface(
                shape = RoundedCornerShape(MeroRadius.card),
                color = colors.surface2,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.sm)
                    .testTag("chat_ended_banner")
            ) {
                Text(
                    text = s.unmatchConfirmBody,
                    style = MeroType.Caption.copy(color = colors.textMuted),
                    modifier = Modifier.padding(MeroSpacing.md)
                )
            }
        } else {
            // Floating Pill Composer
            MeroSurfacePanel(
                cornerRadius = MeroRadius.pill,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.sm)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = MeroSpacing.md, vertical = MeroSpacing.xs)
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = MeroSpacing.sm)
                    ) {
                        val fontFamily = LocalMeroFontFamily.current
                        if (draft.isEmpty()) {
                            Text(
                                text = s.typeMessageHint,
                                style = TextStyle(fontFamily = fontFamily, fontSize = 16.sp, color = colors.textMuted),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = draft,
                            onValueChange = { if (it.length <= 2000) draft = it },
                            textStyle = TextStyle(fontFamily = fontFamily, fontSize = 16.sp, color = colors.text),
                            cursorBrush = SolidColor(colors.primary),
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_message_input")
                        )
                    }

                    MeroIconButton(
                        icon = Icons.Filled.Schedule,
                        contentDescription = s.scheduleMessageTitle,
                        tint = if (conv != null) colors.primary else colors.textMuted,
                        enabled = conv != null,
                        onClick = {
                            MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                            showScheduleDialog = true
                        },
                        testTag = "chat_schedule_message_button"
                    )

                    MeroIconButton(
                        icon = Icons.Filled.Image,
                        contentDescription = s.sendHdPhotoLabel,
                        tint = colors.primary,
                        onClick = {
                            MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                            runCatching {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }.onFailure {
                                legacyImagePicker.launch("image/*")
                            }
                        },
                        testTag = "chat_pick_image_button"
                    )

                    MeroIconButton(
                        icon = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = s.recordVoiceHint,
                        tint = if (isRecording) colors.danger else colors.textMuted,
                        onClick = {
                            MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                            if (isRecording) {
                                isRecording = false
                                recordedDraft = recorder.stopAndEncode()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    if (recorder.start()) isRecording = true
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        testTag = "chat_voice_button"
                    )

                    MeroIconButton(
                        icon = Icons.AutoMirrored.Filled.Send,
                        contentDescription = s.send,
                        tint = if (draft.isNotBlank() && conv != null) colors.onPrimary else colors.textMuted,
                        containerColor = if (draft.isNotBlank() && conv != null) colors.primary else colors.surface2,
                        enabled = draft.isNotBlank() && conv != null,
                        onClick = {
                            val c = conv ?: return@MeroIconButton
                            val msg = draft.trim()
                            if (msg.isNotEmpty()) {
                                MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                                draft = ""
                                onSendText(c, msg)
                            }
                        },
                        testTag = "chat_send_button"
                    )
                }
            }
        }
        }
    }

    val targetToDelete = deleteConfirmTarget
    if (targetToDelete != null && conv != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirmTarget = null },
            containerColor = dialogContainerColor,
            title = { Text(s.deleteMessageLabel, style = MeroType.Heading.copy(color = colors.danger)) },
            text = { Text(s.deleteMessageConfirm, style = MeroType.Body.copy(color = colors.text)) },
            confirmButton = {
                MeroButton(
                    text = s.confirm,
                    onClick = {
                        val target = targetToDelete
                        deleteConfirmTarget = null
                        MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled, strong = true)
                        if (audioState.activeMessageId == target.id) audioController.stop()
                        onDeleteMessage(conv, target)
                    },
                    testTag = "confirm_delete_message"
                )
            },
            dismissButton = {
                MeroSecondaryButton(
                    text = s.cancel,
                    onClick = { deleteConfirmTarget = null },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    val photoMsg = activePhotoToView
    if (photoMsg != null) {
        MeroFullscreenPhotoViewer(
            message = photoMsg,
            isNepali = isNe,
            conversationId = conv?.id.orEmpty(),
            downloadState = downloadStates[photoMsg.id] ?: MediaDownloadState.Idle,
            onDownload = { startMediaDownload(photoMsg) },
            onDismiss = { activePhotoToView = null }
        )
    }

    val vidMsg = activeVideoToPlay
    if (vidMsg != null && (vidMsg.mediaUrl.isNotBlank() || vidMsg.mediaData.isNotBlank() || vidMsg.mediaChunkCount > 0)) {
        MeroVideoPlayerDialog(
            message = vidMsg,
            isNepali = isNe,
            conversationId = conv?.id.orEmpty(),
            downloadState = downloadStates[vidMsg.id] ?: MediaDownloadState.Idle,
            onDownload = { startMediaDownload(vidMsg) },
            onDismiss = { activeVideoToPlay = null }
        )
    }

    if (showUnmatchConfirm && conv != null) {
        AlertDialog(
            onDismissRequest = { showUnmatchConfirm = false },
            containerColor = dialogContainerColor,
            title = { Text(s.unmatchConfirmTitle, style = MeroType.Heading.copy(color = colors.danger)) },
            text = { Text(s.unmatchConfirmBody, style = MeroType.Body.copy(color = colors.text)) },
            confirmButton = {
                MeroButton(
                    text = s.confirm,
                    onClick = {
                        showUnmatchConfirm = false
                        MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled, strong = true)
                        onUnmatchPartner(conv, partnerName)
                    },
                    testTag = "confirm_unmatch_button"
                )
            },
            dismissButton = {
                MeroSecondaryButton(
                    text = s.cancel,
                    onClick = { showUnmatchConfirm = false },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    val activeEditingScheduled = editingScheduledTarget
    if ((showScheduleDialog || activeEditingScheduled != null) && conv != null) {
        ScheduleChatMessageDialog(
            initialText = activeEditingScheduled?.text ?: draft,
            editingMessage = activeEditingScheduled,
            language = language,
            onConfirmNew = { type, msgText, preparedMedia, recordedVoice, targetMs, delayLabel ->
                if (type == "TEXT") {
                    onScheduleMessage(conv, msgText, targetMs, delayLabel) {
                        showScheduleDialog = false
                        draft = ""
                    }
                } else {
                    onScheduleMediaMessage(conv, type, msgText, preparedMedia, recordedVoice, targetMs, delayLabel) {
                        showScheduleDialog = false
                        draft = ""
                    }
                }
            },
            onConfirmUpdate = { existing, msgText, targetMs, delayLabel ->
                onUpdateScheduledMessage(existing, msgText, targetMs, delayLabel) {
                    editingScheduledTarget = null
                }
            },
            onDismiss = {
                showScheduleDialog = false
                editingScheduledTarget = null
            }
        )
    }
}

private enum class ScheduleMode { PRESET, CUSTOM_DELAY, EXACT_DATE_TIME }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleChatMessageDialog(
    initialText: String,
    editingMessage: ScheduledMessage? = null,
    language: AppLanguage,
    onConfirmNew: (
        type: String,
        text: String,
        preparedMedia: PreparedMediaUpload?,
        recordedVoice: RecordedVoiceNote?,
        scheduledForMs: Long,
        delayLabel: String
    ) -> Unit,
    onConfirmUpdate: (
        existing: ScheduledMessage,
        text: String,
        scheduledForMs: Long,
        delayLabel: String
    ) -> Unit = { _, _, _, _ -> },
    onDismiss: () -> Unit
) {
    val colors = LocalMeroColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = AppStrings.forLanguage(language)
    val isNe = language == AppLanguage.NEPALI

    var textDraft by remember(initialText, editingMessage?.id) { mutableStateOf(initialText) }
    var mode by remember(editingMessage?.id) {
        mutableStateOf(if (editingMessage != null) ScheduleMode.EXACT_DATE_TIME else ScheduleMode.PRESET)
    }
    var presetSec by remember { mutableLongStateOf(300L) }
    var customAmount by remember { mutableStateOf("10") }
    var customUnit by remember { mutableStateOf(CustomDurationUnit.MINUTES) }
    var exactTargetMs by remember(editingMessage?.id) {
        val candidate = editingMessage?.scheduledForMs ?: 0L
        mutableLongStateOf(
            if (candidate > System.currentTimeMillis() + 10_000L) candidate
            else System.currentTimeMillis() + 3600_000L
        )
    }
    var formError by remember { mutableStateOf<String?>(null) }

    var attachedMediaType by remember { mutableStateOf("TEXT") }
    var attachedPrepared by remember { mutableStateOf<PreparedMediaUpload?>(null) }
    var attachedVoice by remember { mutableStateOf<RecordedVoiceNote?>(null) }
    var isProcessingAttach by remember { mutableStateOf(false) }
    var isRecordingSchedVoice by remember { mutableStateOf(false) }
    val schedVoiceRecorder = remember { VoiceNoteRecorder(context) }

    DisposableEffect(Unit) {
        onDispose {
            schedVoiceRecorder.cancel()
            runCatching { attachedPrepared?.stagedFile?.delete() }
            runCatching { attachedVoice?.audioFile?.delete() }
        }
    }

    fun clearAttachments() {
        runCatching { attachedPrepared?.stagedFile?.delete() }
        runCatching { attachedVoice?.audioFile?.delete() }
        attachedPrepared = null
        attachedVoice = null
        attachedMediaType = "TEXT"
    }

    val schedImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingAttach = true
                formError = null
                when (val res = MediaHelper.prepareChatImageForUpload(context, uri, hd = true)) {
                    is PreparedMediaResult.Success -> {
                        if (res.media.sizeBytes > MediaHelper.MAX_SCHEDULED_MEDIA_BYTES) {
                            runCatching { res.media.stagedFile.delete() }
                            formError = if (isNe) "२० MB भन्दा सानो फोटो छान्नुहोस्।" else "Choose a photo under 20 MB."
                        } else {
                            clearAttachments()
                            attachedPrepared = res.media
                            attachedMediaType = "IMAGE"
                        }
                    }
                    is PreparedMediaResult.Error -> {
                        formError = if (isNe) res.messageNe else res.messageEn
                    }
                }
                isProcessingAttach = false
            }
        }
    }

    val schedVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingAttach = true
                formError = null
                when (val res = MediaHelper.prepareChatVideoForUpload(context, uri)) {
                    is PreparedMediaResult.Success -> {
                        if (res.media.sizeBytes > MediaHelper.MAX_SCHEDULED_MEDIA_BYTES) {
                            runCatching { res.media.stagedFile.delete() }
                            formError = if (isNe) "२० MB भन्दा सानो भिडियो क्लिप छान्नुहोस्।" else "Choose a video clip under 20 MB."
                        } else {
                            clearAttachments()
                            attachedPrepared = res.media
                            attachedMediaType = "VIDEO"
                        }
                    }
                    is PreparedMediaResult.Error -> {
                        formError = if (isNe) res.messageNe else res.messageEn
                    }
                }
                isProcessingAttach = false
            }
        }
    }

    val schedMicPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (schedVoiceRecorder.start()) isRecordingSchedVoice = true
        } else {
            formError = s.micPermissionNeeded
        }
    }

    val presets = remember(isNe) {
        listOf(
            60L to if (isNe) "१ मिनेट" else "1 min",
            300L to if (isNe) "५ मिनेट" else "5 min",
            900L to if (isNe) "१५ मिनेट" else "15 min",
            3600L to if (isNe) "१ घण्टा" else "1 hour",
            10_800L to if (isNe) "३ घण्टा" else "3 hours",
            86_400L to if (isNe) "१ दिन" else "24 hours"
        )
    }

    fun pickExactDateTime() {
        val base = Calendar.getInstance().apply { timeInMillis = exactTargetMs }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        val picked = Calendar.getInstance().apply {
                            set(year, month, day, hour, minute, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        if (picked.timeInMillis <= System.currentTimeMillis() + 5_000L) {
                            formError = if (isNe) "भविष्यको समय छान्नुहोस्।" else "Choose a future time."
                        } else {
                            exactTargetMs = picked.timeInMillis
                            formError = null
                        }
                    },
                    base.get(Calendar.HOUR_OF_DAY),
                    base.get(Calendar.MINUTE),
                    false
                ).show()
            },
            base.get(Calendar.YEAR),
            base.get(Calendar.MONTH),
            base.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = System.currentTimeMillis() - 1_000L
        }.show()
    }

    val dialogBg = if (LocalMeroUiStyle.current == MeroUiStyle.GLASSMORPHISM) {
        colors.surface.copy(alpha = 0.94f)
    } else {
        colors.surface
    }

    val hasAnyMediaOrText = if (editingMessage != null) {
        editingMessage.type != "TEXT" || textDraft.trim().isNotEmpty()
    } else {
        textDraft.trim().isNotEmpty() || attachedPrepared != null || attachedVoice != null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogBg,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = colors.primary)
                Text(
                    text = if (editingMessage != null) s.scheduleEditRescheduleLabel else s.scheduleMessageTitle,
                    style = MeroType.Heading.copy(color = colors.text)
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (editingMessage != null && editingMessage.type != "TEXT") {
                    Surface(
                        shape = RoundedCornerShape(MeroRadius.small),
                        color = colors.surface2,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when (editingMessage.type) {
                                "IMAGE" -> "📷 ${editingMessage.mediaFileName.ifBlank { s.sendHdPhotoLabel }}"
                                "VIDEO" -> "🎬 ${editingMessage.mediaFileName.ifBlank { s.sendVideoLabel }}"
                                else -> "🎤 ${editingMessage.mediaFileName.ifBlank { "Voice Note" }}"
                            },
                            style = MeroType.Caption.copy(color = colors.primary, fontWeight = FontWeight.Medium),
                            modifier = Modifier.padding(MeroSpacing.sm)
                        )
                    }
                } else if (editingMessage == null) {
                    Text(
                        text = s.scheduleMediaAttachLabel,
                        style = MeroType.Caption.copy(color = colors.textMuted, fontWeight = FontWeight.Medium)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs)
                    ) {
                        MeroChip(
                            label = "📷 ${s.sendHdPhotoLabel}",
                            selected = attachedMediaType == "IMAGE",
                            onClick = {
                                schedImagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            testTag = "schedule_attach_photo_chip"
                        )
                        MeroChip(
                            label = "🎬 ${s.sendVideoLabel}",
                            selected = attachedMediaType == "VIDEO",
                            onClick = {
                                schedVideoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            testTag = "schedule_attach_video_chip"
                        )
                        MeroChip(
                            label = if (isRecordingSchedVoice) "⏹ ${s.cancel}" else "🎤 ${s.scheduleVoiceAttachLabel}",
                            selected = isRecordingSchedVoice || attachedMediaType == "VOICE",
                            onClick = {
                                if (isRecordingSchedVoice) {
                                    isRecordingSchedVoice = false
                                    val rec = schedVoiceRecorder.stopAndEncode()
                                    if (rec != null) {
                                        clearAttachments()
                                        attachedVoice = rec
                                        attachedMediaType = "VOICE"
                                        formError = null
                                    }
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        if (schedVoiceRecorder.start()) isRecordingSchedVoice = true
                                    } else {
                                        schedMicPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            testTag = "schedule_attach_voice_chip"
                        )
                    }

                    if (isProcessingAttach) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.primary)
                            Text(
                                text = if (isNe) "मिडिया तयार हुँदैछ..." else "Preparing media attachment...",
                                style = MeroType.Caption.copy(color = colors.primary)
                            )
                        }
                    }

                    val activePrep = attachedPrepared
                    val activeRecVoice = attachedVoice
                    if (activePrep != null || activeRecVoice != null) {
                        Surface(
                            shape = RoundedCornerShape(MeroRadius.small),
                            color = colors.surface2,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                                modifier = Modifier.padding(horizontal = MeroSpacing.sm, vertical = MeroSpacing.xs)
                            ) {
                                val attachSummary = when {
                                    activePrep != null && attachedMediaType == "VIDEO" ->
                                        "🎬 ${activePrep.fileName} (${MediaFormatters.formatDuration(activePrep.durationMs)} · ${MediaFormatters.formatFileSize(activePrep.sizeBytes)})"
                                    activePrep != null ->
                                        "📷 ${activePrep.fileName} (${activePrep.width}×${activePrep.height})"
                                    activeRecVoice != null ->
                                        "🎤 ${MediaFormatters.formatDurationSec(activeRecVoice.durationSec)} ${if (isNe) "आवाज रेकर्ड तयार" else "Voice Note Ready"}"
                                    else -> ""
                                }
                                Text(
                                    text = attachSummary,
                                    style = MeroType.Caption.copy(color = colors.primary, fontWeight = FontWeight.Medium),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                MeroIconButton(
                                    icon = Icons.Filled.Close,
                                    contentDescription = s.cancel,
                                    tint = colors.danger,
                                    onClick = { clearAttachments() },
                                    testTag = "schedule_clear_media_button"
                                )
                            }
                        }
                    }
                }

                MeroInput(
                    label = if (attachedMediaType == "IMAGE" || attachedMediaType == "VIDEO" || (editingMessage != null && editingMessage.type != "TEXT")) {
                        if (isNe) "क्याप्सन (ऐच्छिक)" else "Caption (optional)"
                    } else {
                        if (isNe) "पठाउने सन्देश" else "Message to send"
                    },
                    value = textDraft,
                    onValueChange = { if (it.length <= 2000) textDraft = it; formError = null },
                    placeholder = s.typeMessageHint,
                    singleLine = false,
                    maxLines = 4,
                    testTag = "schedule_message_text_input"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs)
                ) {
                    MeroChip(
                        label = if (isNe) "छिटो अवधि" else "Quick Delay",
                        selected = mode == ScheduleMode.PRESET,
                        onClick = { mode = ScheduleMode.PRESET; formError = null },
                        testTag = "schedule_mode_preset"
                    )
                    MeroChip(
                        label = if (isNe) "कस्टम अवधि" else "Custom Period",
                        selected = mode == ScheduleMode.CUSTOM_DELAY,
                        onClick = { mode = ScheduleMode.CUSTOM_DELAY; formError = null },
                        testTag = "schedule_mode_custom"
                    )
                    MeroChip(
                        label = s.schedulePickDateTimeLabel,
                        selected = mode == ScheduleMode.EXACT_DATE_TIME,
                        onClick = { mode = ScheduleMode.EXACT_DATE_TIME; formError = null },
                        testTag = "schedule_mode_datetime"
                    )
                }

                when (mode) {
                    ScheduleMode.PRESET -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs)
                        ) {
                            presets.forEach { (sec, label) ->
                                MeroChip(
                                    label = label,
                                    selected = presetSec == sec,
                                    onClick = { presetSec = sec },
                                    testTag = "schedule_preset_$sec"
                                )
                            }
                        }
                    }
                    ScheduleMode.CUSTOM_DELAY -> {
                        MeroInput(
                            label = if (isNe) "अवधि संख्या" else "Delay amount",
                            value = customAmount,
                            onValueChange = { raw ->
                                customAmount = raw.filter { it.isDigit() }.take(4)
                                formError = null
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            testTag = "schedule_custom_amount_input"
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs)
                        ) {
                            CustomDurationUnit.entries.forEach { unit ->
                                MeroChip(
                                    label = if (isNe) unit.labelNe else unit.labelEn,
                                    selected = customUnit == unit,
                                    onClick = { customUnit = unit },
                                    testTag = "schedule_custom_unit_${unit.name.lowercase()}"
                                )
                            }
                        }
                    }
                    ScheduleMode.EXACT_DATE_TIME -> {
                        val fmt = SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault()).format(Date(exactTargetMs))
                        MeroSecondaryButton(
                            text = fmt,
                            leadingIcon = Icons.Filled.CalendarMonth,
                            onClick = { pickExactDateTime() },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "schedule_pick_datetime_button"
                        )
                    }
                }

                if (!formError.isNullOrBlank()) {
                    Text(
                        text = formError.orEmpty(),
                        style = MeroType.Caption.copy(color = colors.danger)
                    )
                }
            }
        },
        confirmButton = {
            MeroButton(
                text = if (editingMessage != null) s.saveChanges else s.scheduleMessageButton,
                enabled = hasAnyMediaOrText && !isProcessingAttach && !isRecordingSchedVoice,
                onClick = {
                    val clean = textDraft.trim()
                    if (!hasAnyMediaOrText) {
                        formError = if (isNe) "सन्देश लेख्नुहोस् वा मिडिया छान्नुहोस्।" else "Enter a message or attach media."
                        return@MeroButton
                    }
                    val now = System.currentTimeMillis()
                    val (targetMs, delayLabel) = when (mode) {
                        ScheduleMode.PRESET -> {
                            val label = presets.firstOrNull { it.first == presetSec }?.second ?: "${presetSec / 60L}m"
                            (now + presetSec * 1000L) to label
                        }
                        ScheduleMode.CUSTOM_DELAY -> {
                            val amt = customAmount.toLongOrNull() ?: 0L
                            if (amt <= 0L) {
                                formError = if (isNe) "कम्तीमा १ राख्नुहोस्।" else "Enter 1 or greater."
                                return@MeroButton
                            }
                            val sec = (amt * customUnit.secondsPerUnit).coerceAtLeast(10L)
                            val unitLbl = if (isNe) customUnit.labelNe else customUnit.labelEn
                            (now + sec * 1000L) to "$amt $unitLbl"
                        }
                        ScheduleMode.EXACT_DATE_TIME -> {
                            if (exactTargetMs <= now + 5_000L) {
                                formError = if (isNe) "भविष्यको समय छान्नुहोस्।" else "Choose a future time."
                                return@MeroButton
                            }
                            val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(exactTargetMs))
                            exactTargetMs to fmt
                        }
                    }

                    if (editingMessage != null) {
                        onConfirmUpdate(editingMessage, clean, targetMs, delayLabel)
                    } else {
                        val finalType = attachedMediaType
                        val prep = attachedPrepared
                        val recV = attachedVoice
                        // Transfer staged file lifecycle cleanly to ViewModel so dialog onDispose does not delete it early
                        attachedPrepared = null
                        attachedVoice = null
                        onConfirmNew(finalType, clean, prep, recV, targetMs, delayLabel)
                    }
                },
                testTag = "confirm_schedule_message_button"
            )
        },
        dismissButton = {
            MeroSecondaryButton(
                text = s.cancel,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    message: ChatMessage,
    conversationId: String = "",
    isMe: Boolean,
    isNepali: Boolean,
    trustedNowMs: Long,
    audioState: AudioPlaybackUiState,
    downloadState: MediaDownloadState,
    deleteLabel: String,
    saveLabel: String,
    savedLabel: String,
    openDocLabel: String = "Open",
    stickerLabel: String = "Sticker",
    onToggleVoicePlay: () -> Unit,
    onSeekVoice: (Long) -> Unit,
    onCycleVoiceSpeed: () -> Unit,
    onOpenPhoto: () -> Unit,
    onOpenVideo: () -> Unit,
    onOpenDocument: () -> Unit = {},
    onDownloadMedia: () -> Unit,
    onRequestDelete: (() -> Unit)?
) {
    val colors = LocalMeroColors.current
    val context = LocalContext.current
    val isSticker = message.type == "STICKER"
    val bubbleBg = if (isMe) colors.primary else colors.surface
    val bubbleFg = if (isMe) colors.onPrimary else colors.text
    val linkColor = if (isMe) colors.onPrimary else colors.primary
    val timeText = remember(message.createdAt) {
        val date = message.createdAt?.toDate()
        if (date != null) SimpleDateFormat("h:mm a", Locale.getDefault()).format(date) else ""
    }
    val extractedLinks = remember(message.text) {
        ChatLinkHelper.extractLinks(message.text)
    }
    val expiresAtMs = remember(message) { DisappearingMediaEvaluator.computeExpiresAtMs(message) }

    Row(
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        val uiStyle = LocalMeroUiStyle.current
        val bubbleBorder = when {
            isMe && uiStyle == MeroUiStyle.GLASSMORPHISM -> Color.White.copy(alpha = 0.35f)
            isMe -> Color.Transparent
            else -> colors.border
        }
        val boxModifier = if (isSticker) {
            Modifier
                .widthIn(max = 228.dp)
                .combinedClickable(
                    onClick = {},
                    onLongClick = { onRequestDelete?.invoke() }
                )
                .testTag("chat_bubble_${message.id}")
        } else {
            Modifier
                .widthIn(max = 288.dp)
                .meroStyledSurface(
                    cornerRadius = MeroRadius.card,
                    fillColor = bubbleBg,
                    borderColor = bubbleBorder
                )
                .combinedClickable(
                    onClick = {},
                    onLongClick = { onRequestDelete?.invoke() }
                )
                .testTag("chat_bubble_${message.id}")
        }
        Box(modifier = boxModifier) {
            Column(
                verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                horizontalAlignment = if (isSticker) {
                    if (isMe) Alignment.End else Alignment.Start
                } else Alignment.Start,
                modifier = Modifier.padding(if (isSticker) MeroSpacing.xs else MeroSpacing.md)
            ) {
                when (message.type) {
                    "STICKER" -> {
                        MeroStickerImage(
                            message = message,
                            conversationId = conversationId,
                            contentDescription = stickerLabel,
                            modifier = Modifier.testTag("chat_sticker_${message.id}")
                        )
                        Surface(
                            shape = RoundedCornerShape(MeroRadius.pill),
                            color = colors.surface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                                modifier = Modifier.padding(horizontal = MeroSpacing.sm, vertical = 2.dp)
                            ) {
                                if (timeText.isNotBlank()) {
                                    Text(
                                        text = timeText,
                                        style = MeroType.Caption.copy(color = colors.textMuted)
                                    )
                                }
                                IconButton(
                                    onClick = onDownloadMedia,
                                    enabled = downloadState !is MediaDownloadState.Progress,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("media_download_btn_${message.id}")
                                ) {
                                    Icon(
                                        imageVector = if (downloadState is MediaDownloadState.Saved) Icons.Filled.Check else Icons.Filled.Download,
                                        contentDescription = saveLabel,
                                        tint = if (downloadState is MediaDownloadState.Saved) colors.success else colors.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                if (onRequestDelete != null) {
                                    IconButton(
                                        onClick = onRequestDelete,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("chat_delete_msg_${message.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = deleteLabel,
                                            tint = colors.danger,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    "IMAGE" -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(MeroRadius.small))
                                .clickable(onClick = onOpenPhoto)
                                .testTag("chat_open_photo_${message.id}")
                        ) {
                            MeroMediaPreviewImage(
                                messageId = message.id,
                                mediaData = message.mediaData,
                                mediaUrl = message.mediaUrl,
                                thumbnailData = message.thumbnailData,
                                thumbnailUrl = message.thumbnailUrl,
                                naturalWidth = message.mediaWidth,
                                naturalHeight = message.mediaHeight,
                                contentDescription = "Shared photo",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (message.text.isNotBlank()) {
                            Text(
                                text = message.text,
                                style = MeroType.Body.copy(color = bubbleFg)
                            )
                        }
                        MediaBubbleActionRow(
                            bubbleFg = bubbleFg,
                            expiresAtMs = expiresAtMs,
                            trustedNowMs = trustedNowMs,
                            isNepali = isNepali,
                            downloadState = downloadState,
                            saveLabel = saveLabel,
                            savedLabel = savedLabel,
                            onDownload = onDownloadMedia,
                            testTag = "media_download_btn_${message.id}"
                        )
                    }
                    "VIDEO" -> {
                        val vidDurMs = if (message.mediaDurationMs > 0L) {
                            message.mediaDurationMs
                        } else {
                            message.audioDurationSec.coerceAtLeast(1) * 1000L
                        }
                        val hasVisualThumb = message.thumbnailData.isNotBlank() || message.thumbnailUrl.isNotBlank()
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(MeroRadius.small))
                                .clickable(onClick = onOpenVideo)
                                .testTag("chat_play_video_${message.id}")
                        ) {
                            if (hasVisualThumb) {
                                MeroMediaPreviewImage(
                                    messageId = message.id,
                                    thumbnailData = message.thumbnailData,
                                    thumbnailUrl = message.thumbnailUrl,
                                    naturalWidth = message.mediaWidth,
                                    naturalHeight = message.mediaHeight,
                                    contentDescription = "Video preview",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .background(colors.surface2)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Play video",
                                        tint = colors.primary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(MeroRadius.pill),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(MeroSpacing.sm)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                                    modifier = Modifier.padding(horizontal = MeroSpacing.sm, vertical = MeroSpacing.xs)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Videocam,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = MediaFormatters.formatDuration(vidDurMs),
                                        style = MeroType.Caption.copy(color = colors.text, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                        if (message.text.isNotBlank()) {
                            Text(
                                text = message.text,
                                style = MeroType.Body.copy(color = bubbleFg)
                            )
                        }
                        MediaBubbleActionRow(
                            bubbleFg = bubbleFg,
                            expiresAtMs = expiresAtMs,
                            trustedNowMs = trustedNowMs,
                            isNepali = isNepali,
                            downloadState = downloadState,
                            saveLabel = saveLabel,
                            savedLabel = savedLabel,
                            onDownload = onDownloadMedia,
                            testTag = "media_download_btn_${message.id}"
                        )
                    }
                    "VOICE" -> {
                        val isThisActive = audioState.activeMessageId == message.id
                        val isThisPlaying = isThisActive && audioState.isPlaying
                        val isThisBuffering = isThisActive && audioState.isBuffering
                        val totalDurMs = if (isThisActive && audioState.durationMs > 0L) {
                            audioState.durationMs
                        } else if (message.mediaDurationMs > 0L) {
                            message.mediaDurationMs
                        } else {
                            message.audioDurationSec.coerceAtLeast(1) * 1000L
                        }
                        val posMs = if (isThisActive) audioState.positionMs.coerceIn(0L, totalDurMs) else 0L
                        var scrubbingVoice by remember(message.id) { mutableStateOf(false) }
                        var scrubVoiceMs by remember(message.id) { mutableLongStateOf(0L) }
                        val shownPosMs = if (scrubbingVoice) scrubVoiceMs else posMs

                        Column(verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                MeroIconButton(
                                    icon = if (isThisPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isThisPlaying) "Pause" else "Play",
                                    tint = bubbleBg,
                                    containerColor = bubbleFg,
                                    onClick = onToggleVoicePlay,
                                    testTag = "voice_play_${message.id}"
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Slider(
                                        value = (shownPosMs.toFloat() / totalDurMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f),
                                        onValueChange = { frac ->
                                            if (isThisActive) {
                                                scrubbingVoice = true
                                                scrubVoiceMs = (frac * totalDurMs).toLong()
                                            }
                                        },
                                        onValueChangeFinished = {
                                            if (isThisActive) {
                                                scrubbingVoice = false
                                                onSeekVoice(scrubVoiceMs)
                                            }
                                        },
                                        colors = SliderDefaults.colors(
                                            thumbColor = bubbleFg,
                                            activeTrackColor = bubbleFg,
                                            inactiveTrackColor = if (isMe) colors.border else colors.surface2
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(28.dp)
                                            .testTag("voice_seek_${message.id}")
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "${MediaFormatters.formatDuration(shownPosMs)} / ${MediaFormatters.formatDuration(totalDurMs)}",
                                            style = MeroType.Caption.copy(color = bubbleFg)
                                        )
                                        if (isThisBuffering) {
                                            CircularProgressIndicator(
                                                color = bubbleFg,
                                                strokeWidth = 1.5.dp,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (isThisActive && !audioState.errorMessage.isNullOrBlank()) {
                                Text(
                                    text = audioState.errorMessage.orEmpty(),
                                    style = MeroType.Caption.copy(color = bubbleFg)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(MeroRadius.pill),
                                    color = colors.surface2,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 44.dp)
                                        .clip(RoundedCornerShape(MeroRadius.pill))
                                        .clickable(onClick = onCycleVoiceSpeed)
                                        .testTag("voice_speed_${message.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                                        modifier = Modifier.padding(horizontal = MeroSpacing.sm, vertical = MeroSpacing.xs)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Speed,
                                            contentDescription = "Playback speed",
                                            tint = colors.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        val speedTxt = if (audioState.playbackSpeed == 1.0f || audioState.playbackSpeed == 2.0f) {
                                            "${audioState.playbackSpeed.toInt()}x"
                                        } else {
                                            "${audioState.playbackSpeed}x"
                                        }
                                        Text(
                                            text = speedTxt,
                                            style = MeroType.Caption.copy(color = colors.text, fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                                MediaBubbleActionRow(
                                    bubbleFg = bubbleFg,
                                    expiresAtMs = null,
                                    trustedNowMs = trustedNowMs,
                                    isNepali = isNepali,
                                    downloadState = downloadState,
                                    saveLabel = saveLabel,
                                    savedLabel = savedLabel,
                                    onDownload = onDownloadMedia,
                                    testTag = "media_download_btn_${message.id}",
                                    fillMax = false
                                )
                            }
                        }
                    }
                    "DOCUMENT" -> {
                        val docExt = message.mediaFileName
                            .substringAfterLast('.', "")
                            .ifBlank { MediaFormatters.extensionForMime(message.mediaMimeType, "FILE") }
                            .uppercase()
                            .take(6)
                        val docName = message.mediaFileName.ifBlank { "Document" }
                        val sizeText = if (message.mediaSizeBytes > 0L) {
                            MediaFormatters.formatFileSize(message.mediaSizeBytes)
                        } else ""
                        val mimeTag = message.mediaMimeType.substringAfterLast('/').uppercase()
                        val subLabel = listOf(sizeText, mimeTag).filter { it.isNotBlank() }.joinToString(" · ")

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(MeroRadius.small))
                                .background(colors.surface2)
                                .clickable(onClick = onOpenDocument)
                                .padding(MeroSpacing.sm)
                                .testTag("chat_doc_card_${message.id}")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(MeroRadius.small),
                                color = colors.primary,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Text(
                                        text = docExt,
                                        style = MeroType.Caption.copy(color = colors.onPrimary, fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = docName,
                                    style = MeroType.Body.copy(color = colors.text, fontWeight = FontWeight.Medium),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (subLabel.isNotBlank()) {
                                    Text(
                                        text = subLabel,
                                        style = MeroType.Caption.copy(color = colors.textMuted),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (message.text.isNotBlank()) {
                            Text(
                                text = message.text,
                                style = MeroType.Body.copy(color = bubbleFg)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(MeroRadius.pill),
                                color = colors.surface2,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(MeroRadius.pill))
                                    .clickable(onClick = onOpenDocument)
                                    .testTag("chat_open_doc_${message.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                                    modifier = Modifier.padding(horizontal = MeroSpacing.md, vertical = MeroSpacing.xs)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = openDocLabel,
                                        tint = colors.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = openDocLabel,
                                        style = MeroType.Caption.copy(color = colors.text, fontWeight = FontWeight.Medium)
                                    )
                                }
                            }
                            MediaBubbleActionRow(
                                bubbleFg = bubbleFg,
                                expiresAtMs = null,
                                trustedNowMs = trustedNowMs,
                                isNepali = isNepali,
                                downloadState = downloadState,
                                saveLabel = saveLabel,
                                savedLabel = savedLabel,
                                onDownload = onDownloadMedia,
                                testTag = "media_download_btn_${message.id}",
                                fillMax = false
                            )
                        }
                    }
                    else -> {
                        if (extractedLinks.isEmpty()) {
                            Text(
                                text = message.text,
                                style = MeroType.Body.copy(color = bubbleFg)
                            )
                        } else {
                            val annotated = remember(message.text, extractedLinks, linkColor) {
                                buildAnnotatedString {
                                    var cursor = 0
                                    extractedLinks.forEach { link ->
                                        if (link.start > cursor) {
                                            append(message.text.substring(cursor, link.start))
                                        }
                                        withLink(
                                            LinkAnnotation.Url(
                                                url = link.normalizedUri,
                                                styles = TextLinkStyles(
                                                    style = SpanStyle(
                                                        color = linkColor,
                                                        fontWeight = FontWeight.Medium,
                                                        textDecoration = TextDecoration.Underline
                                                    )
                                                ),
                                                linkInteractionListener = {
                                                    ChatLinkHelper.openLinkSafely(context, link.normalizedUri)
                                                }
                                            )
                                        ) {
                                            append(link.raw)
                                        }
                                        cursor = link.end
                                    }
                                    if (cursor < message.text.length) {
                                        append(message.text.substring(cursor))
                                    }
                                }
                            }
                            Text(
                                text = annotated,
                                style = MeroType.Body.copy(color = bubbleFg)
                            )
                            extractedLinks.take(2).forEach { link ->
                                Surface(
                                    shape = RoundedCornerShape(MeroRadius.small),
                                    color = colors.surface2,
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(MeroRadius.small))
                                        .clickable { ChatLinkHelper.openLinkSafely(context, link.normalizedUri) }
                                        .testTag("chat_link_preview_${message.id}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                                        modifier = Modifier.padding(horizontal = MeroSpacing.sm, vertical = MeroSpacing.xs)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Link,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = link.displayLabel,
                                            style = MeroType.Caption.copy(color = colors.text, fontWeight = FontWeight.Medium),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "Open link",
                                            tint = colors.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (!isSticker) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (timeText.isNotBlank()) {
                            Text(
                                text = timeText,
                                style = MeroType.Caption.copy(color = if (isMe) bubbleFg else colors.textMuted)
                            )
                        }
                        if (onRequestDelete != null) {
                            Spacer(Modifier.width(MeroSpacing.xs))
                            IconButton(
                                onClick = onRequestDelete,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("chat_delete_msg_${message.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = deleteLabel,
                                    tint = bubbleFg,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaBubbleActionRow(
    bubbleFg: androidx.compose.ui.graphics.Color,
    expiresAtMs: Long?,
    trustedNowMs: Long,
    isNepali: Boolean,
    downloadState: MediaDownloadState,
    saveLabel: String,
    savedLabel: String,
    onDownload: () -> Unit,
    testTag: String,
    fillMax: Boolean = true
) {
    val colors = LocalMeroColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = if (fillMax) Modifier.fillMaxWidth() else Modifier
    ) {
        if (expiresAtMs != null) {
            val countdown = DisappearingMediaPresets.formatRemainingCountdown(expiresAtMs, trustedNowMs, isNepali)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs)
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = "Disappearing timer",
                    tint = bubbleFg,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = countdown,
                    style = MeroType.Caption.copy(color = bubbleFg, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else if (fillMax) {
            Spacer(Modifier.width(MeroSpacing.xs))
        }

        Surface(
            shape = RoundedCornerShape(MeroRadius.pill),
            color = colors.surface2,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier
                .defaultMinSize(minHeight = 44.dp)
                .clip(RoundedCornerShape(MeroRadius.pill))
                .clickable(enabled = downloadState !is MediaDownloadState.Progress, onClick = onDownload)
                .testTag(testTag)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                modifier = Modifier.padding(horizontal = MeroSpacing.md, vertical = MeroSpacing.xs)
            ) {
                when (downloadState) {
                    is MediaDownloadState.Progress -> {
                        CircularProgressIndicator(
                            progress = { downloadState.fraction },
                            color = colors.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${(downloadState.fraction * 100).toInt()}%",
                            style = MeroType.Caption.copy(color = colors.text, fontWeight = FontWeight.Bold)
                        )
                    }
                    is MediaDownloadState.Saved -> {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = savedLabel,
                            tint = colors.success,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = savedLabel,
                            style = MeroType.Caption.copy(color = colors.success, fontWeight = FontWeight.Bold)
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = saveLabel,
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = saveLabel,
                            style = MeroType.Caption.copy(color = colors.text, fontWeight = FontWeight.Medium)
                        )
                    }
                }
            }
        }
    }
}
