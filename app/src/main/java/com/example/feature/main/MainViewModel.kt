package com.example.feature.main

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.LocalAppPreferences
import com.example.core.data.MeroMayaluRepository
import com.example.core.data.PreferencesRepository
import com.example.core.designsystem.MeroFontCatalog
import com.example.core.designsystem.MeroThemeCatalog
import com.example.core.designsystem.MeroThemeMode
import com.example.core.designsystem.MeroUiStyle
import com.example.core.domain.ActiveMatchLock
import com.example.core.domain.BlockRecord
import com.example.core.domain.CallSession
import com.example.core.domain.ChatMessage
import com.example.core.domain.Connection
import com.example.core.domain.Conversation
import com.example.core.domain.CulturePost
import com.example.core.domain.CustomEventReminder
import com.example.core.domain.HangoutItinerary
import com.example.core.domain.HeritagePlacesResult
import com.example.core.domain.InterestRequest
import com.example.core.domain.InviteCodeRecord
import com.example.core.domain.MeetupInvitation
import com.example.core.domain.PollVote
import com.example.core.domain.PrivateUser
import com.example.core.domain.PublicProfile
import com.example.core.domain.SavedHangoutPlan
import com.example.core.domain.SavedNote
import com.example.core.domain.ScheduledMessage
import com.example.core.domain.SecretCompliment
import com.example.core.domain.TodoItem
import com.example.core.domain.TogetherMemory
import com.example.core.domain.UiState
import com.example.core.firebase.MapsGroundingService
import com.example.BuildConfig
import com.example.core.domain.InterestQuotaHelper
import com.example.core.localization.AppLanguage
import com.example.core.localization.AppStrings
import com.example.core.media.DisappearingMediaEvaluator
import com.example.core.media.MeroStorageMediaManager
import com.example.core.media.TrustedClock
import com.example.core.notifications.CustomScheduleManager
import com.example.core.update.GitHubReleaseInfo
import com.example.core.update.GitHubUpdateManager
import com.example.core.util.DataExportHelper
import com.example.core.util.ExportUserData
import com.example.core.util.LocationServiceHelper
import com.example.core.util.MediaFormatters
import com.example.core.util.MediaHelper
import com.example.core.util.PreparedMediaUpload
import com.example.core.util.RecordedVoiceNote
import com.example.core.util.WallpaperImportResult
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class DiscoverySubTab { NEARBY, FOR_YOU, HERITAGE }

sealed interface MeroPushEvent {
    data class NewIncomingRequest(val senderName: String) : MeroPushEvent
    data class NewMessage(val senderName: String, val preview: String) : MeroPushEvent
    data class DisappearingMediaExpired(val count: Int) : MeroPushEvent
    data class ScheduledMessageSent(val partnerName: String, val preview: String) : MeroPushEvent
    data class CustomEventReminderDue(val reminder: CustomEventReminder) : MeroPushEvent
}

data class MainSessionUi(
    val isLoadingProfile: Boolean = true,
    val privateUser: PrivateUser? = null,
    val publicProfile: PublicProfile? = null,
    val error: String? = null
)

class MainViewModel(
    private val repository: MeroMayaluRepository,
    private val prefsRepository: PreferencesRepository,
    private val mapsService: MapsGroundingService,
    val currentUserId: String,
    private val appContext: Context? = null
) : ViewModel() {

    private val _session = MutableStateFlow(MainSessionUi())
    val session: StateFlow<MainSessionUi> = _session.asStateFlow()

    val localPrefs: StateFlow<LocalAppPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalAppPreferences())

    private val _rawDiscovery = MutableStateFlow<UiState<List<PublicProfile>>>(UiState.Loading)
    private val _dismissedIds = MutableStateFlow<Set<String>>(emptySet())
    private val _blockedUsers = MutableStateFlow<List<BlockRecord>>(emptyList())
    val blockedUsers: StateFlow<List<BlockRecord>> = _blockedUsers.asStateFlow()

    private val _connections = MutableStateFlow<List<Connection>>(emptyList())
    val connections: StateFlow<List<Connection>> = _connections.asStateFlow()

    val activeMatchLock: StateFlow<ActiveMatchLock?> = repository.observeActiveMatchLock()
        .catch { err -> Log.w(TAG, "activeMatchLock flow error: ${err.message}") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val hasFixedMatch: StateFlow<Boolean> = combine(activeMatchLock, _connections, localPrefs) { lock, conns, prefs ->
        prefs.fixedMatchEnabled && (lock != null || conns.any { it.status == "ACTIVE" })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val scheduledMessages: StateFlow<List<ScheduledMessage>> = repository.observeScheduledMessages()
        .catch { err -> Log.w(TAG, "scheduledMessages flow error: ${err.message}") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customReminders: StateFlow<List<CustomEventReminder>> = repository.observeCustomReminders()
        .catch { err -> Log.w(TAG, "customReminders flow error: ${err.message}") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val incomingRequests: StateFlow<UiState<List<InterestRequest>>> = repository.observeIncomingRequests()
        .map<List<InterestRequest>, UiState<List<InterestRequest>>> { UiState.Success(it) }
        .catch { err -> emit(UiState.Error(extractReadableError(err))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val outgoingRequests: StateFlow<UiState<List<InterestRequest>>> = repository.observeOutgoingRequests()
        .map<List<InterestRequest>, UiState<List<InterestRequest>>> { UiState.Success(it) }
        .catch { err -> emit(UiState.Error(extractReadableError(err))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val sentTargetUids: StateFlow<Set<String>> = repository.observeSentTargetUids()
        .catch { err -> Log.w(TAG, "sentTargetUids flow error: ${err.message}") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val alreadyInterestedTargetUids: StateFlow<Set<String>> = combine(
        sentTargetUids,
        outgoingRequests
    ) { lockedTargets, outgoingState ->
        val outgoingTargets = (outgoingState as? UiState.Success)?.data.orEmpty().map { it.toUid }
        lockedTargets + outgoingTargets
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val conversations: StateFlow<UiState<List<Conversation>>> = repository.observeConversations()
        .map<List<Conversation>, UiState<List<Conversation>>> { UiState.Success(it) }
        .catch { err -> emit(UiState.Error(extractReadableError(err))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val culturePosts: StateFlow<UiState<List<CulturePost>>> = combine(
        repository.observeCulturePosts()
            .map<List<CulturePost>, UiState<List<CulturePost>>> { UiState.Success(it) }
            .catch { err -> emit(UiState.Error(extractReadableError(err))) },
        _blockedUsers
    ) { state, blocked ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val nowMs = System.currentTimeMillis()
                val blockedSet = blocked.map { it.blockedUid }.toSet()
                UiState.Success(
                    state.data.filter { post ->
                        post.authorUid !in blockedSet &&
                            (post.authorUid == currentUserId ||
                                post.scheduledAt == null ||
                                post.scheduledAt.toDate().time <= nowMs)
                    }
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val savedNotes: StateFlow<UiState<List<SavedNote>>> = repository.observeSavedNotes()
        .map<List<SavedNote>, UiState<List<SavedNote>>> { UiState.Success(it) }
        .catch { err -> emit(UiState.Error(extractReadableError(err))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val todoItems: StateFlow<UiState<List<TodoItem>>> = repository.observeTodoItems()
        .map<List<TodoItem>, UiState<List<TodoItem>>> { UiState.Success(it) }
        .catch { err -> emit(UiState.Error(extractReadableError(err))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myInviteCode: StateFlow<InviteCodeRecord?> = repository.observeMyInviteCode()
        .catch { err -> Log.w(TAG, "invite code flow error: ${err.message}") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val savedHangoutPlans: StateFlow<List<SavedHangoutPlan>> = repository.observeSavedHangoutPlans()
        .catch { err -> Log.w(TAG, "saved hangout plans error: ${err.message}") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val meetupInvites: StateFlow<List<MeetupInvitation>> = repository.observeMeetupInvites()
        .catch { err -> Log.w(TAG, "meetup invites error: ${err.message}") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val receivedCompliments: StateFlow<List<SecretCompliment>> = repository.observeReceivedCompliments()
        .catch { err -> Log.w(TAG, "compliments error: ${err.message}") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeCallSession: StateFlow<CallSession?> = repository.observeCallSessions()
        .map { list ->
            val nowSec = System.currentTimeMillis() / 1000L
            list.firstOrNull { call ->
                val createdSec = call.createdAt?.seconds ?: nowSec
                val ageSec = (nowSec - createdSec).coerceAtLeast(0L)
                when (call.status) {
                    "RINGING" -> ageSec <= 90L
                    "ACCEPTED" -> ageSec <= 7200L
                    else -> false
                }
            }
        }
        .catch { err -> Log.w(TAG, "call session flow error: ${err.message}") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _selectedActivityFilter = MutableStateFlow<String?>(null)
    val selectedActivityFilter: StateFlow<String?> = _selectedActivityFilter.asStateFlow()

    private val _hangoutPlannerState = MutableStateFlow<UiState<HangoutItinerary>?>(null)
    val hangoutPlannerState: StateFlow<UiState<HangoutItinerary>?> = _hangoutPlannerState.asStateFlow()

    private val _isHangoutAiEnhancing = MutableStateFlow(false)
    val isHangoutAiEnhancing: StateFlow<Boolean> = _isHangoutAiEnhancing.asStateFlow()

    private val _discoverySubTab = MutableStateFlow(DiscoverySubTab.FOR_YOU)
    val discoverySubTab: StateFlow<DiscoverySubTab> = _discoverySubTab.asStateFlow()

    val filteredDiscovery: StateFlow<UiState<List<PublicProfile>>> = combine(
        _rawDiscovery,
        _dismissedIds,
        _blockedUsers,
        _connections,
        _discoverySubTab,
        _session,
        _selectedActivityFilter
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val raw = values[0] as UiState<List<PublicProfile>>
        @Suppress("UNCHECKED_CAST")
        val dismissed = values[1] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val blocked = values[2] as List<BlockRecord>
        @Suppress("UNCHECKED_CAST")
        val conns = values[3] as List<Connection>
        val tab = values[4] as DiscoverySubTab
        val sessionUi = values[5] as MainSessionUi
        val activityFilter = values[6] as String?

        when (raw) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> raw
            is UiState.Success -> {
                val blockedSet = blocked.map { it.blockedUid }.toSet()
                val connectedSet = conns.flatMap { it.memberUids }.filter { it != currentUserId }.toSet()
                val myProfile = sessionUi.publicProfile
                val eligibleBase = raw.data.filter { p ->
                    p.uid != currentUserId &&
                        p.uid !in dismissed &&
                        p.uid !in blockedSet &&
                        p.uid !in connectedSet
                }
                val eligible = if (!activityFilter.isNullOrBlank()) {
                    val activityMatched = eligibleBase.filter { p ->
                        activityFilter in p.favoriteActivities ||
                            p.interests.any { it.contains(activityFilter, ignoreCase = true) }
                    }
                    activityMatched.ifEmpty { eligibleBase }
                } else {
                    eligibleBase
                }
                val ranked = when (tab) {
                    DiscoverySubTab.NEARBY -> {
                        val sortedByKm = eligible.sortedBy { candidate ->
                            LocationServiceHelper.estimateDistanceKm(myProfile, candidate) ?: 999
                        }
                        val sameDistrict = sortedByKm.filter {
                            myProfile != null && it.district.equals(myProfile.district, ignoreCase = true)
                        }
                        if (sameDistrict.isNotEmpty()) {
                            sameDistrict + sortedByKm.filterNot { it in sameDistrict }
                        } else {
                            sortedByKm
                        }
                    }
                    DiscoverySubTab.FOR_YOU -> {
                        eligible.sortedByDescending { candidate ->
                            LocationServiceHelper.computeCompatibility(myProfile, candidate).totalPercent
                        }
                    }
                    DiscoverySubTab.HERITAGE -> {
                        eligible.sortedByDescending {
                            (if (it.culturalBadge.isNotBlank()) 2 else 0) + it.prompts.size
                        }
                    }
                }
                UiState.Success(ranked)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _interestSentTarget = MutableStateFlow<PublicProfile?>(null)
    val interestSentTarget: StateFlow<PublicProfile?> = _interestSentTarget.asStateFlow()

    private val _celebrationPair = MutableStateFlow<Pair<String, String>?>(null) // name, conversationId
    val celebrationPair: StateFlow<Pair<String, String>?> = _celebrationPair.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _undoDismissTargetUid = MutableStateFlow<String?>(null)
    val undoDismissTargetUid: StateFlow<String?> = _undoDismissTargetUid.asStateFlow()

    private val _isActionBusy = MutableStateFlow(false)
    val isActionBusy: StateFlow<Boolean> = _isActionBusy.asStateFlow()

    private val _culturePlacesState = MutableStateFlow<UiState<HeritagePlacesResult>?>(null)
    val culturePlacesState: StateFlow<UiState<HeritagePlacesResult>?> = _culturePlacesState.asStateFlow()

    private val _pushEvents = MutableSharedFlow<MeroPushEvent>(extraBufferCapacity = 8)
    val pushEvents: SharedFlow<MeroPushEvent> = _pushEvents.asSharedFlow()

    private val _availableGithubUpdate = MutableStateFlow<GitHubReleaseInfo?>(null)
    val availableGithubUpdate: StateFlow<GitHubReleaseInfo?> = _availableGithubUpdate.asStateFlow()

    private val _latestGithubRelease = MutableStateFlow<GitHubReleaseInfo?>(null)
    val latestGithubRelease: StateFlow<GitHubReleaseInfo?> = _latestGithubRelease.asStateFlow()

    private val _isCheckingGithubUpdate = MutableStateFlow(false)
    val isCheckingGithubUpdate: StateFlow<Boolean> = _isCheckingGithubUpdate.asStateFlow()

    private var discoveryJob: Job? = null
    private var observedGender: String? = null
    private var toastJob: Job? = null
    private var hangoutAiJob: Job? = null
    private var heritageSearchJob: Job? = null
    private var autoUpdateCheckedOnce = false

    init {
        viewModelScope.launch {
            val initial = runCatching { prefsRepository.preferencesFlow.first() }.getOrNull()
            if (initial != null && initial.lastKnownServerMs > 0L) {
                TrustedClock.restorePersistedAnchor(
                    lastKnownServerMs = initial.lastKnownServerMs,
                    savedElapsedMs = initial.lastAnchorElapsedMs
                )
            }
            if (initial?.autoUpdateCheckEnabled != false && !autoUpdateCheckedOnce) {
                autoUpdateCheckedOnce = true
                checkForGitHubUpdates(manual = false)
            }
        }
        startObservingSession()
        startObservingSafetyAndConnections()
        startObservingPushEvents()
        startExtremeAutomationLoops()
    }

    private fun startExtremeAutomationLoops() {
        // 1. Optional Auto-Accept Incoming Interests (stops immediately once Fixed Match starts)
        val attemptedAutoAcceptIds = mutableSetOf<String>()
        viewModelScope.launch {
            combine(incomingRequests, localPrefs, hasFixedMatch, _session) { reqState, prefs, matched, sess ->
                Triple(reqState, prefs.autoAcceptInterests && !matched, sess.publicProfile)
            }.collect { (reqState, canAutoAccept, myPub) ->
                if (!canAutoAccept || myPub == null) return@collect
                val pending = (reqState as? UiState.Success)?.data.orEmpty()
                    .firstOrNull { it.status == "PENDING" && it.id !in attemptedAutoAcceptIds }
                    ?: return@collect
                attemptedAutoAcceptIds.add(pending.id)
                runCatching {
                    repository.approveInterestRequest(
                        pending,
                        myPub,
                        toFixedMatchEnabled = localPrefs.value.fixedMatchEnabled
                    )
                }.onSuccess {
                    val convId = repository.pairId(pending.fromUid, pending.toUid)
                    _celebrationPair.value = pending.fromName to convId
                }
            }
        }

        // 2. Foreground 2s due-ticker for Scheduled Messages & Custom Event Reminders
        val dispatchingMessageIds = mutableSetOf<String>()
        val triggeringReminderIds = mutableSetOf<String>()
        viewModelScope.launch {
            while (true) {
                val nowMs = System.currentTimeMillis()
                val dueMessages = scheduledMessages.value.filter { msg ->
                    msg.status == "PENDING" && msg.scheduledForMs <= nowMs && msg.id !in dispatchingMessageIds
                }
                for (msg in dueMessages) {
                    dispatchingMessageIds.add(msg.id)
                    launch {
                        try {
                            when (repository.dispatchScheduledMessage(msg, appContext)) {
                                MeroMayaluRepository.DispatchOutcome.SENT -> {
                                    _pushEvents.tryEmit(
                                        MeroPushEvent.ScheduledMessageSent(
                                            partnerName = msg.partnerName,
                                            preview = CustomScheduleManager.formatScheduledPreview(msg)
                                        )
                                    )
                                }
                                MeroMayaluRepository.DispatchOutcome.RETRY -> {
                                    delay(8_000L)
                                    dispatchingMessageIds.remove(msg.id)
                                }
                                MeroMayaluRepository.DispatchOutcome.SKIPPED,
                                MeroMayaluRepository.DispatchOutcome.PERMANENT_FAILED -> Unit
                            }
                        } catch (_: Throwable) {
                            delay(8_000L)
                            dispatchingMessageIds.remove(msg.id)
                        }
                    }
                }

                val dueReminders = customReminders.value.filter { rem ->
                    !rem.triggered && rem.remindAtMs <= nowMs && rem.id !in triggeringReminderIds
                }
                for (rem in dueReminders) {
                    triggeringReminderIds.add(rem.id)
                    launch {
                        repository.markCustomReminderTriggered(rem.id)
                        _pushEvents.tryEmit(MeroPushEvent.CustomEventReminderDue(rem))
                    }
                }
                delay(2000L)
            }
        }
    }

    private fun startObservingSession() {
        viewModelScope.launch {
            combine(
                repository.observePrivateUser(currentUserId),
                repository.observePublicProfile(currentUserId)
            ) { priv, pub -> priv to pub }
                .catch { err ->
                    _session.value = MainSessionUi(
                        isLoadingProfile = false,
                        error = extractReadableError(err)
                    )
                }
                .collect { (priv, pub) ->
                    _session.value = MainSessionUi(
                        isLoadingProfile = false,
                        privateUser = priv,
                        publicProfile = pub,
                        error = null
                    )
                    if (priv != null) {
                        syncRemotePrefsToLocal(priv)
                        if (TrustedClock.hasTrustedAnchor()) {
                            prefsRepository.recordServerClockAnchor(
                                serverMs = TrustedClock.currentTrustedTimeMs(),
                                elapsedMs = SystemClock.elapsedRealtime()
                            )
                        }
                        if (observedGender != priv.gender) {
                            startDiscoveryForGender(priv.gender)
                        }
                    }
                }
        }
    }

    private fun syncRemotePrefsToLocal(priv: PrivateUser) {
        viewModelScope.launch {
            val current = localPrefs.value
            val remoteLang = AppLanguage.fromCode(priv.language)
            val remoteTheme = MeroThemeCatalog.fromId(priv.theme)
            val remoteFont = MeroFontCatalog.fromId(priv.fontStyle)
            val remoteMode = MeroThemeMode.fromId(priv.themeMode)
            val remoteUiStyle = MeroUiStyle.fromId(priv.uiStyle)
            if (current.language != remoteLang) prefsRepository.setLanguage(remoteLang)
            if (current.themeCatalog != remoteTheme) prefsRepository.setThemeCatalog(remoteTheme)
            if (current.fontCatalog != remoteFont) prefsRepository.setFontCatalog(remoteFont)
            if (current.themeMode != remoteMode) prefsRepository.setThemeMode(remoteMode)
            if (current.uiStyle != remoteUiStyle) prefsRepository.setUiStyle(remoteUiStyle)
            if (current.useBikramSambat != priv.useBikramSambat) {
                prefsRepository.setUseBikramSambat(priv.useBikramSambat)
            }
            if (current.reducedMotion != priv.reducedMotion) {
                prefsRepository.setReducedMotion(priv.reducedMotion)
            }
            if (current.showOnlineStatus != priv.showOnlineStatus) {
                prefsRepository.setShowOnlineStatus(priv.showOnlineStatus)
            }
            if (current.disappearingMediaDurationSec != priv.disappearingMediaDurationSec) {
                prefsRepository.setDisappearingMediaDurationSec(priv.disappearingMediaDurationSec)
            }
            if (current.autoAcceptInterests != priv.autoAcceptInterests) {
                prefsRepository.setAutoAcceptInterests(priv.autoAcceptInterests)
            }
            if (current.fixedMatchEnabled != priv.fixedMatchEnabled) {
                prefsRepository.setFixedMatchEnabled(priv.fixedMatchEnabled)
            }
            if (!priv.fixedMatchEnabled && activeMatchLock.value != null) {
                repository.syncOwnMatchLock(enabled = false)
            }
            if (current.callAutoApproveEnabled != priv.callAutoApproveEnabled ||
                (current.callAutoApproveDelaySec != priv.callAutoApproveDelaySec && priv.callAutoApproveDelaySec in 1..300)
            ) {
                val targetDelay = if (priv.callAutoApproveDelaySec in 1..300) {
                    priv.callAutoApproveDelaySec
                } else {
                    current.callAutoApproveDelaySec
                }
                prefsRepository.setCallAutoApprove(
                    enabled = priv.callAutoApproveEnabled,
                    delaySec = targetDelay
                )
            }
        }
    }

    private fun startDiscoveryForGender(gender: String) {
        observedGender = gender
        discoveryJob?.cancel()
        discoveryJob = viewModelScope.launch {
            _rawDiscovery.value = UiState.Loading
            repository.observeDiscoveryFeed(gender)
                .catch { err -> _rawDiscovery.value = UiState.Error(extractReadableError(err)) }
                .collect { list -> _rawDiscovery.value = UiState.Success(list) }
        }
    }

    private fun startObservingSafetyAndConnections() {
        viewModelScope.launch {
            repository.observeDismissedIds()
                .catch { err -> Log.w(TAG, "dismissed flow error: ${err.message}") }
                .collect { _dismissedIds.value = it }
        }
        viewModelScope.launch {
            repository.observeBlockedUsers()
                .catch { err -> Log.w(TAG, "blocked flow error: ${err.message}") }
                .collect { _blockedUsers.value = it }
        }
        viewModelScope.launch {
            repository.observeConnections()
                .catch { err -> Log.w(TAG, "connections flow error: ${err.message}") }
                .collect { _connections.value = it }
        }
    }

    private fun startObservingPushEvents() {
        viewModelScope.launch {
            var initialized = false
            val seenIds = mutableSetOf<String>()
            incomingRequests.collect { state ->
                if (state is UiState.Success) {
                    val pending = state.data.filter { it.status == "PENDING" }
                    if (!initialized) {
                        seenIds.addAll(pending.map { it.id })
                        initialized = true
                    } else {
                        pending.filter { it.id !in seenIds }.forEach { req ->
                            seenIds.add(req.id)
                            _pushEvents.tryEmit(MeroPushEvent.NewIncomingRequest(req.fromName))
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            var initialized = false
            val lastTimestamps = mutableMapOf<String, Long>()
            conversations.collect { state ->
                if (state is UiState.Success) {
                    if (!initialized) {
                        state.data.forEach { conv ->
                            lastTimestamps[conv.id] = conv.lastMessageAt?.toDate()?.time ?: 0L
                        }
                        initialized = true
                    } else {
                        state.data.forEach { conv ->
                            val ts = conv.lastMessageAt?.toDate()?.time ?: 0L
                            val prev = lastTimestamps[conv.id] ?: 0L
                            if (ts > prev && conv.lastMessageText.isNotBlank() && conv.status != "MUTED") {
                                lastTimestamps[conv.id] = ts
                                val partnerName = if (conv.userAId == currentUserId) conv.userBName else conv.userAName
                                _pushEvents.tryEmit(MeroPushEvent.NewMessage(partnerName, conv.lastMessageText))
                            }
                        }
                    }
                }
            }
        }
    }

    fun selectDiscoverySubTab(tab: DiscoverySubTab) {
        _discoverySubTab.value = tab
    }

    fun clearInterestSentOverlay() {
        _interestSentTarget.value = null
    }

    fun clearCelebration() {
        _celebrationPair.value = null
    }

    fun showToast(message: String, undoTargetUid: String? = null) {
        toastJob?.cancel()
        _toastMessage.value = message
        _undoDismissTargetUid.value = undoTargetUid
        toastJob = viewModelScope.launch {
            delay(4000L)
            _toastMessage.value = null
            _undoDismissTargetUid.value = null
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _toastMessage.value = null
        _undoDismissTargetUid.value = null
    }

    fun retryDiscovery() {
        val g = _session.value.privateUser?.gender ?: return
        observedGender = null
        startDiscoveryForGender(g)
    }

    fun saveProfile(
        privateUser: PrivateUser,
        publicProfile: PublicProfile,
        isInitialCreate: Boolean,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching {
                repository.saveProfile(privateUser, publicProfile, isInitialCreate)
            }.onSuccess {
                onComplete()
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
            _isActionBusy.value = false
        }
    }

    fun dailyCooldownRemainingMs(): Long {
        val outgoing = (outgoingRequests.value as? UiState.Success)?.data.orEmpty()
        val fallbackLatest = outgoing.maxByOrNull { it.createdAt?.seconds ?: 0L }?.createdAt
        val nowMs = TrustedClock.currentTrustedTimeMs().coerceAtLeast(System.currentTimeMillis())
        return InterestQuotaHelper.remainingDailyCooldownMs(
            lastInterestSentAt = _session.value.privateUser?.lastInterestSentAt,
            fallbackLatestOutgoingAt = fallbackLatest,
            nowTrustedMs = nowMs
        )
    }

    fun sendInterest(
        target: PublicProfile,
        activeOutgoingErrorMsg: String,
        isNepali: Boolean = localPrefs.value.language == AppLanguage.NEPALI
    ) {
        val myPublic = _session.value.publicProfile ?: return
        if (hasFixedMatch.value) {
            val partnerName = activeMatchLock.value?.partnerName.orEmpty().ifBlank { "your match" }
            val msg = if (isNepali) {
                "$partnerName सँग फिक्स म्याच सक्रिय छ। अरू प्रोफाइलमा नयाँ चासो पठाउन मिल्दैन।"
            } else {
                "Fixed Match active with $partnerName. You cannot send new interests while in an active match."
            }
            showToast(msg)
            return
        }
        if (target.uid in alreadyInterestedTargetUids.value) {
            val msg = if (isNepali) {
                "${target.displayName} लाई पहिले नै चासो पठाइसकिएको छ। एउटै प्रोफाइलमा दोहोरो चासो निषेध छ।"
            } else {
                "Interest already sent to ${target.displayName}. Multiple interests on the same profile are denied by default."
            }
            showToast(msg)
            return
        }
        val outgoing = (outgoingRequests.value as? UiState.Success)?.data.orEmpty()
        if (outgoing.any { it.status == "PENDING" }) {
            showToast(activeOutgoingErrorMsg)
            return
        }
        val cooldownMs = dailyCooldownRemainingMs()
        if (cooldownMs > 0L) {
            val waitLabel = InterestQuotaHelper.formatCooldownDuration(cooldownMs, isNepali)
            val msg = if (isNepali) {
                "तपाईंले आजको १ चासो पठाइसक्नुभयो। अर्को चासो $waitLabel पछि पठाउनुहोस्।"
            } else {
                "Daily limit: 1 interest per 24h day. Next interest available in $waitLabel."
            }
            showToast(msg)
            return
        }
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching {
                val activeId = _session.value.privateUser?.activeOutgoingRequestId.orEmpty()
                if (activeId.isNotBlank()) {
                    repository.clearResolvedOutgoingRequest()
                }
                repository.sendInterestRequest(myPublic, target)
            }.onSuccess {
                _interestSentTarget.value = target
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
            _isActionBusy.value = false
        }
    }

    fun dismissProfile(targetUid: String, toastText: String) {
        viewModelScope.launch {
            runCatching {
                repository.dismissProfile(targetUid)
            }.onSuccess {
                showToast(toastText, undoTargetUid = targetUid)
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
        }
    }

    fun undoDismiss() {
        val target = _undoDismissTargetUid.value ?: return
        dismissToast()
        viewModelScope.launch {
            runCatching { repository.undoDismissProfile(target) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun approveIncomingRequest(request: InterestRequest) {
        val myPublic = _session.value.publicProfile ?: return
        val isNe = localPrefs.value.language == AppLanguage.NEPALI
        if (hasFixedMatch.value) {
            showToast(
                if (isNe) "पहिले नै फिक्स म्याच सक्रिय छ। अर्को स्वीकार गर्न पहिले अनम्याच गर्नुहोस्।"
                else "Fixed Match already active. Unmatch first before approving another request."
            )
            return
        }
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching {
                repository.approveInterestRequest(
                    request,
                    myPublic,
                    toFixedMatchEnabled = localPrefs.value.fixedMatchEnabled
                )
            }.onSuccess {
                val convId = repository.pairId(request.fromUid, request.toUid)
                _celebrationPair.value = request.fromName to convId
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
            _isActionBusy.value = false
        }
    }

    fun declineIncomingRequest(requestId: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching { repository.declineInterestRequest(requestId) }
                .onFailure { err -> showToast(extractReadableError(err)) }
            _isActionBusy.value = false
        }
    }

    fun withdrawOutgoingRequest(requestId: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching { repository.withdrawInterestRequest(requestId) }
                .onFailure { err -> showToast(extractReadableError(err)) }
            _isActionBusy.value = false
        }
    }

    fun observeConversation(conversationId: String) = repository.observeConversation(conversationId)

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        combine(
            repository.observeMessages(conversationId),
            localPrefs
        ) { rawList, prefs ->
            val trustedNowMs = TrustedClock.currentTrustedTimeMs()
            rawList.filterNot { msg ->
                DisappearingMediaEvaluator.isExpired(msg, trustedNowMs, prefs.expiredMediaTombstones)
            }
        }

    fun observeRawMessages(conversationId: String): Flow<List<ChatMessage>> =
        repository.observeMessages(conversationId)

    fun sendChatMessage(
        conversation: Conversation,
        type: String,
        text: String = "",
        mediaData: String = "",
        audioDurationSec: Int = 0,
        waveform: List<Int> = emptyList(),
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching {
                val disappearingSec = if (type == "IMAGE" || type == "VIDEO") {
                    localPrefs.value.disappearingMediaDurationSec
                } else {
                    0L
                }
                repository.sendMessage(
                    conversation = conversation,
                    type = type,
                    text = text,
                    mediaData = mediaData,
                    audioDurationSec = audioDurationSec,
                    waveform = waveform,
                    disappearingDurationSec = disappearingSec
                )
            }.onSuccess {
                onDone()
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
        }
    }

    fun sendPreparedMediaMessage(
        context: Context? = null,
        conversation: Conversation,
        type: String,
        prepared: PreparedMediaUpload,
        captionText: String = "",
        onProgress: (Float) -> Unit = {},
        onDone: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val msgId = UUID.randomUUID().toString()
            val disappearingSec = if (type == "IMAGE" || type == "VIDEO") {
                localPrefs.value.disappearingMediaDurationSec
            } else {
                0L
            }
            val durationSec = (prepared.durationMs / 1000L).toInt().let {
                if (type == "VIDEO") it.coerceAtLeast(1) else 0
            }

            val uploadResult = MeroStorageMediaManager.uploadMessageMedia(
                context = context,
                conversationId = conversation.id,
                messageId = msgId,
                senderUid = currentUserId,
                memberUids = conversation.memberUids,
                prepared = prepared,
                onProgress = onProgress
            )

            try {
                if (uploadResult.isSuccess) {
                    val paths = uploadResult.getOrThrow()
                    try {
                        repository.sendMessage(
                            conversation = conversation,
                            type = type,
                            text = captionText,
                            mediaData = "",
                            audioDurationSec = durationSec,
                            mediaUrl = paths.mediaUrl,
                            mediaStoragePath = paths.mediaStoragePath,
                            thumbnailData = prepared.thumbnailDataUri,
                            thumbnailUrl = paths.thumbnailUrl,
                            thumbnailStoragePath = paths.thumbnailStoragePath,
                            mediaWidth = prepared.width,
                            mediaHeight = prepared.height,
                            mediaDurationMs = prepared.durationMs,
                            mediaMimeType = prepared.mimeType,
                            mediaSizeBytes = prepared.sizeBytes,
                            mediaFileName = prepared.fileName,
                            mediaChunkCount = paths.mediaChunkCount,
                            disappearingDurationSec = disappearingSec,
                            messageIdOverride = msgId
                        )
                        if (context != null) {
                            val defaultExt = when (type) {
                                "VIDEO" -> "mp4"
                                "IMAGE" -> "jpg"
                                "STICKER" -> prepared.fileName.substringAfterLast('.', "png").lowercase().ifBlank { "png" }
                                "VOICE" -> "m4a"
                                else -> prepared.fileName.substringAfterLast('.', "bin").lowercase().ifBlank { "bin" }
                            }
                            val ext = MediaFormatters.extensionForMime(prepared.mimeType, defaultExt)
                            MeroStorageMediaManager.cacheLocalMediaCopy(context, msgId, ext, prepared.stagedFile)
                        }
                        onDone()
                    } catch (fsErr: Exception) {
                        MeroStorageMediaManager.deleteMessageAssets(paths.mediaStoragePath, paths.thumbnailStoragePath)
                        if (paths.mediaChunkCount > 0) {
                            MeroStorageMediaManager.deleteMessageChunks(conversation.id, msgId, context)
                        }
                        val msg = extractReadableError(fsErr)
                        showToast(msg)
                        onError(msg)
                    }
                } else if (prepared.inlineFallbackDataUri.isNotBlank()) {
                    onProgress(0.85f)
                    repository.sendMessage(
                        conversation = conversation,
                        type = type,
                        text = captionText,
                        mediaData = prepared.inlineFallbackDataUri,
                        audioDurationSec = durationSec,
                        thumbnailData = prepared.thumbnailDataUri,
                        mediaWidth = prepared.width,
                        mediaHeight = prepared.height,
                        mediaDurationMs = prepared.durationMs,
                        mediaMimeType = prepared.mimeType,
                        mediaSizeBytes = prepared.sizeBytes,
                        mediaFileName = prepared.fileName,
                        disappearingDurationSec = disappearingSec,
                        messageIdOverride = msgId
                    )
                    if (context != null) {
                        val defaultExt = when (type) {
                            "VIDEO" -> "mp4"
                            "IMAGE" -> "jpg"
                            "STICKER" -> prepared.fileName.substringAfterLast('.', "png").lowercase().ifBlank { "png" }
                            "VOICE" -> "m4a"
                            else -> prepared.fileName.substringAfterLast('.', "bin").lowercase().ifBlank { "bin" }
                        }
                        val ext = MediaFormatters.extensionForMime(prepared.mimeType, defaultExt)
                        MeroStorageMediaManager.cacheLocalMediaCopy(context, msgId, ext, prepared.stagedFile)
                    }
                    onProgress(1f)
                    onDone()
                } else {
                    val uploadErr = uploadResult.exceptionOrNull()
                    val readable = sanitizeMediaUploadError(
                        raw = uploadErr?.localizedMessage,
                        mediaType = type,
                        isNepali = localPrefs.value.language == AppLanguage.NEPALI
                    )
                    showToast(readable)
                    onError(readable)
                }
            } finally {
                runCatching { prepared.stagedFile.delete() }
            }
        }
    }

    fun sendRecordedVoiceMessage(
        context: Context? = null,
        conversation: Conversation,
        recorded: RecordedVoiceNote,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val isNe = localPrefs.value.language == AppLanguage.NEPALI
            val msgId = UUID.randomUUID().toString()
            val file = recorded.audioFile
            var mediaUrl = ""
            var mediaStoragePath = ""
            var mediaChunkCount = 0
            var mediaData = recorded.base64Audio
            try {
                if (file != null && file.exists()) {
                    val upload = MeroStorageMediaManager.uploadVoiceFile(
                        context = context,
                        conversationId = conversation.id,
                        messageId = msgId,
                        senderUid = currentUserId,
                        memberUids = conversation.memberUids,
                        audioFile = file
                    )
                    if (upload.isSuccess) {
                        val paths = upload.getOrThrow()
                        mediaUrl = paths.mediaUrl
                        mediaStoragePath = paths.mediaStoragePath
                        mediaChunkCount = paths.mediaChunkCount
                        if (mediaData.length > 480_000 || mediaChunkCount > 0) mediaData = ""
                    }
                }
                if (mediaUrl.isBlank() && mediaData.isBlank() && mediaChunkCount <= 0) {
                    showToast(
                        if (isNe) "छोटो आवाज सन्देश रेकर्ड गरी पुनः प्रयास गर्नुहोस्।"
                        else "Choose a shorter voice note and try again."
                    )
                    return@launch
                }
                repository.sendMessage(
                    conversation = conversation,
                    type = "VOICE",
                    mediaData = mediaData,
                    audioDurationSec = recorded.durationSec,
                    waveform = recorded.waveform,
                    mediaUrl = mediaUrl,
                    mediaStoragePath = mediaStoragePath,
                    mediaDurationMs = recorded.durationMs,
                    mediaMimeType = "audio/mp4",
                    mediaSizeBytes = file?.length() ?: 0L,
                    mediaFileName = "MeroMayalu_Voice_${msgId.take(6)}.m4a",
                    mediaChunkCount = mediaChunkCount,
                    messageIdOverride = msgId
                )
                onDone()
            } catch (err: Exception) {
                if (mediaStoragePath.isNotBlank()) {
                    MeroStorageMediaManager.deleteMessageAssets(mediaStoragePath, "")
                }
                if (mediaChunkCount > 0) {
                    MeroStorageMediaManager.deleteMessageChunks(conversation.id, msgId, context)
                }
                showToast(extractReadableError(err))
            } finally {
                runCatching { file?.delete() }
            }
        }
    }

    fun purgeExpiredMessages(context: Context, conversationId: String, candidates: List<ChatMessage>) {
        if (candidates.isEmpty()) return
        viewModelScope.launch {
            val trustedNow = TrustedClock.currentTrustedTimeMs()
            val currentTombstones = localPrefs.value.expiredMediaTombstones
            val newlyExpired = candidates.filter { msg ->
                val expMs = DisappearingMediaEvaluator.computeExpiresAtMs(msg)
                val timeExpired = msg.expired || (expMs != null && trustedNow >= expMs)
                timeExpired && msg.id !in currentTombstones
            }
            if (newlyExpired.isEmpty()) return@launch

            newlyExpired.forEach { msg ->
                MeroStorageMediaManager.deleteLocalCachedFilesForMessage(context, msg.id)
            }
            prefsRepository.addExpiredMediaTombstones(newlyExpired.map { it.id })
            if (TrustedClock.hasTrustedAnchor()) {
                prefsRepository.recordServerClockAnchor(
                    serverMs = trustedNow,
                    elapsedMs = SystemClock.elapsedRealtime()
                )
            }
            _pushEvents.tryEmit(MeroPushEvent.DisappearingMediaExpired(newlyExpired.size))
            newlyExpired.forEach { msg ->
                repository.deleteExpiredMessage(conversationId, msg)
            }
        }
    }

    fun deleteChatMessage(context: Context, conversationId: String, message: ChatMessage, successToast: String) {
        viewModelScope.launch {
            MeroStorageMediaManager.deleteLocalCachedFilesForMessage(context, message.id)
            runCatching { repository.deleteMessage(conversationId, message) }
                .onSuccess { showToast(successToast) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun toggleMuteConversation(conversationId: String, currentlyMuted: Boolean) {
        viewModelScope.launch {
            runCatching { repository.toggleConversationMute(conversationId, currentlyMuted) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun blockUser(targetUid: String, confirmationMsg: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching { repository.blockUser(targetUid) }
                .onSuccess { showToast(confirmationMsg) }
                .onFailure { err -> showToast(extractReadableError(err)) }
            _isActionBusy.value = false
        }
    }

    fun unmatchPartner(
        conversationId: String,
        partnerUid: String,
        confirmationMsg: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching { repository.unmatchConnection(conversationId, partnerUid) }
                .onSuccess {
                    showToast(confirmationMsg)
                    onDone()
                }
                .onFailure { err -> showToast(extractReadableError(err)) }
            _isActionBusy.value = false
        }
    }

    fun unblockUser(targetUid: String) {
        viewModelScope.launch {
            runCatching { repository.unblockUser(targetUid) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun submitReport(targetUid: String, category: String, details: String, confirmationMsg: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching { repository.submitReport(targetUid, category, details) }
                .onSuccess { showToast(confirmationMsg) }
                .onFailure { err -> showToast(extractReadableError(err)) }
            _isActionBusy.value = false
        }
    }

    fun updateLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepository.setLanguage(language)
            if (_session.value.privateUser != null) {
                runCatching { repository.updatePreferences(mapOf("language" to language.code)) }
            }
        }
    }

    fun updateThemeCatalog(catalog: MeroThemeCatalog) {
        viewModelScope.launch {
            prefsRepository.setThemeCatalog(catalog)
            if (_session.value.privateUser != null) {
                runCatching { repository.updatePreferences(mapOf("theme" to catalog.id)) }
            }
        }
    }

    fun updateFontCatalog(font: MeroFontCatalog) {
        viewModelScope.launch {
            prefsRepository.setFontCatalog(font)
            if (_session.value.privateUser != null) {
                runCatching { repository.updatePreferences(mapOf("fontStyle" to font.id)) }
            }
        }
    }

    fun updateThemeMode(mode: MeroThemeMode) {
        viewModelScope.launch {
            prefsRepository.setThemeMode(mode)
            if (_session.value.privateUser != null) {
                runCatching { repository.updatePreferences(mapOf("themeMode" to mode.id)) }
            }
        }
    }

    fun updateUiStyle(uiStyle: MeroUiStyle) {
        viewModelScope.launch {
            prefsRepository.setUiStyle(uiStyle)
            if (_session.value.privateUser != null) {
                runCatching { repository.updatePreferences(mapOf("uiStyle" to uiStyle.id)) }
            }
        }
    }

    fun importHomepageWallpaper(context: Context, uri: Uri) {
        val isNe = localPrefs.value.language == AppLanguage.NEPALI
        viewModelScope.launch {
            _isActionBusy.value = true
            when (
                val res = MediaHelper.prepareHomepageWallpaperFromGallery(
                    context = context,
                    uri = uri,
                    previousWallpaperPath = localPrefs.value.homepageWallpaperPath
                )
            ) {
                is WallpaperImportResult.Success -> {
                    prefsRepository.setHomepageWallpaperPath(res.localPath)
                    showToast(
                        if (isNe) AppStrings.Nepali.wallpaperUpdatedToast else AppStrings.English.wallpaperUpdatedToast
                    )
                }
                is WallpaperImportResult.Error -> {
                    showToast(if (isNe) res.messageNe else res.messageEn)
                }
            }
            _isActionBusy.value = false
        }
    }

    fun removeHomepageWallpaper() {
        val isNe = localPrefs.value.language == AppLanguage.NEPALI
        viewModelScope.launch {
            MediaHelper.deleteWallpaperFile(localPrefs.value.homepageWallpaperPath)
            prefsRepository.setHomepageWallpaperPath("")
            showToast(
                if (isNe) AppStrings.Nepali.wallpaperRemovedToast else AppStrings.English.wallpaperRemovedToast
            )
        }
    }

    fun setAutoHighRefreshRate(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setAutoHighRefreshRate(enabled)
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setAppLockEnabled(enabled)
        }
    }

    fun setShowOnlineStatus(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setShowOnlineStatus(enabled)
            if (_session.value.privateUser != null) {
                runCatching { repository.updatePreferences(mapOf("showOnlineStatus" to enabled)) }
                    .onFailure { err -> showToast(extractReadableError(err)) }
            }
        }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setHapticFeedbackEnabled(enabled)
        }
    }

    fun setDailyRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setDailyRemindersEnabled(enabled)
        }
    }

    fun setRingtone(channel: String, ringtoneId: String, customUri: String? = null) {
        viewModelScope.launch {
            prefsRepository.setRingtone(channel, ringtoneId, customUri)
        }
    }

    fun markDisclaimerAccepted() {
        viewModelScope.launch {
            prefsRepository.markDisclaimerAccepted(currentUserId)
        }
    }

    fun setAutoAcceptInterests(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setAutoAcceptInterests(enabled)
            if (_session.value.privateUser != null) {
                runCatching { repository.updatePreferences(mapOf("autoAcceptInterests" to enabled)) }
                    .onFailure { err -> showToast(extractReadableError(err)) }
            }
        }
    }

    fun setFixedMatchEnabled(enabled: Boolean) {
        val isNe = localPrefs.value.language == AppLanguage.NEPALI
        viewModelScope.launch {
            prefsRepository.setFixedMatchEnabled(enabled)
            if (_session.value.privateUser != null) {
                runCatching {
                    repository.updatePreferences(mapOf("fixedMatchEnabled" to enabled))
                    val activeConn = _connections.value.firstOrNull { it.status == "ACTIVE" }
                    val partnerName = if (activeConn != null) {
                        val conv = (conversations.value as? UiState.Success)?.data
                            ?.firstOrNull { it.id == activeConn.conversationId || it.id == activeConn.id }
                        if (conv != null) {
                            if (conv.userAId == currentUserId) conv.userBName else conv.userAName
                        } else ""
                    } else ""
                    repository.syncOwnMatchLock(
                        enabled = enabled,
                        activeConnection = activeConn,
                        partnerName = partnerName
                    )
                }.onSuccess {
                    val toast = if (enabled) {
                        if (isNe) "फिक्स म्याच मोड सक्रिय गरियो।" else "Fixed Match mode turned ON."
                    } else {
                        if (isNe) "फिक्स म्याच मोड बन्द गरियो — अब नयाँ चासो पठाउन र स्वीकार गर्न सकिन्छ।"
                        else "Fixed Match mode turned OFF — sending and accepting interests unlocked."
                    }
                    showToast(toast)
                }.onFailure { err ->
                    showToast(extractReadableError(err))
                }
            }
        }
    }

    fun setCallAutoApprove(enabled: Boolean? = null, delaySec: Int? = null) {
        viewModelScope.launch {
            val currentPrefs = localPrefs.value
            val nextEnabled = enabled ?: currentPrefs.callAutoApproveEnabled
            val nextDelay = delaySec?.coerceIn(1, 300)
            val patch = mutableMapOf<String, Any>()
            if (enabled != null) {
                patch["callAutoApproveEnabled"] = nextEnabled
            }
            if (nextDelay != null) {
                patch["callAutoApproveDelaySec"] = nextDelay
            }
            if (enabled != null || nextDelay != null) {
                prefsRepository.setCallAutoApprove(enabled = nextEnabled, delaySec = nextDelay)
            }
            if (patch.isNotEmpty() && _session.value.privateUser != null) {
                runCatching { repository.updatePreferences(patch) }
                    .onFailure { err -> showToast(extractReadableError(err)) }
            }
        }
    }

    fun scheduleChatMessage(
        context: Context,
        conversation: Conversation,
        text: String,
        scheduledForMs: Long,
        delayLabel: String,
        successToast: String,
        onDone: () -> Unit = {}
    ) {
        scheduleMediaMessage(
            context = context,
            conversation = conversation,
            type = "TEXT",
            captionText = text,
            preparedMedia = null,
            recordedVoice = null,
            scheduledForMs = scheduledForMs,
            delayLabel = delayLabel,
            successToast = successToast,
            onDone = onDone
        )
    }

    fun scheduleMediaMessage(
        context: Context,
        conversation: Conversation,
        type: String,
        captionText: String,
        preparedMedia: PreparedMediaUpload? = null,
        recordedVoice: RecordedVoiceNote? = null,
        scheduledForMs: Long,
        delayLabel: String,
        successToast: String,
        onDone: () -> Unit = {}
    ) {
        val partnerUid = if (conversation.userAId == currentUserId) conversation.userBId else conversation.userAId
        val partnerName = if (conversation.userAId == currentUserId) conversation.userBName else conversation.userAName
        val isNe = localPrefs.value.language == AppLanguage.NEPALI
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching {
                val schedId = UUID.randomUUID().toString()
                val cleanType = type.uppercase().takeIf { it in setOf("TEXT", "IMAGE", "VIDEO", "VOICE") } ?: "TEXT"
                var stagedPath = ""
                var mediaMimeType = ""
                var mediaFileName = ""
                var mediaDurationMs = 0L
                var mediaSizeBytes = 0L
                var mediaWidth = 0
                var mediaHeight = 0
                var thumbnailData = ""
                var audioDurationSec = 0
                var waveform = emptyList<Int>()

                when {
                    preparedMedia != null && (cleanType == "IMAGE" || cleanType == "VIDEO") -> {
                        if (preparedMedia.sizeBytes > MediaHelper.MAX_SCHEDULED_MEDIA_BYTES) {
                            throw IllegalArgumentException(
                                if (cleanType == "VIDEO") {
                                    if (isNe) "२० MB भन्दा सानो भिडियो क्लिप छान्नुहोस्।" else "Choose a video clip under 20 MB."
                                } else {
                                    if (isNe) "२० MB भन्दा सानो फोटो छान्नुहोस्।" else "Choose a photo under 20 MB."
                                }
                            )
                        }
                        val defaultExt = if (cleanType == "VIDEO") "mp4" else "jpg"
                        val ext = MediaFormatters.extensionForMime(preparedMedia.mimeType, defaultExt)
                        val staged = MediaHelper.stageScheduledMediaFile(context, preparedMedia.stagedFile, schedId, ext)
                            ?: throw IllegalStateException(
                                if (isNe) "मिडिया फाइल तयार गर्न सकिएन।" else "Could not prepare scheduled media file."
                            )
                        stagedPath = staged.absolutePath
                        mediaMimeType = preparedMedia.mimeType
                        mediaFileName = preparedMedia.fileName
                        mediaDurationMs = preparedMedia.durationMs
                        mediaSizeBytes = staged.length()
                        mediaWidth = preparedMedia.width
                        mediaHeight = preparedMedia.height
                        thumbnailData = preparedMedia.thumbnailDataUri
                        audioDurationSec = if (cleanType == "VIDEO") (preparedMedia.durationMs / 1000L).toInt().coerceAtLeast(1) else 0
                    }
                    recordedVoice != null && cleanType == "VOICE" -> {
                        val srcVoice = recordedVoice.audioFile
                            ?: throw IllegalStateException(if (isNe) "आवाज रेकर्ड फाइल उपलब्ध छैन।" else "Voice recording unavailable.")
                        if (srcVoice.length() > MediaHelper.MAX_SCHEDULED_MEDIA_BYTES) {
                            throw IllegalArgumentException(
                                if (isNe) "२० MB भन्दा सानो आवाज सन्देश छान्नुहोस्।" else "Choose a voice note under 20 MB."
                            )
                        }
                        val staged = MediaHelper.stageScheduledMediaFile(context, srcVoice, schedId, "m4a")
                            ?: throw IllegalStateException(if (isNe) "आवाज फाइल तयार गर्न सकिएन।" else "Could not stage voice recording.")
                        stagedPath = staged.absolutePath
                        mediaMimeType = "audio/mp4"
                        mediaFileName = "MeroMayalu_Voice_${schedId.take(6)}.m4a"
                        mediaDurationMs = recordedVoice.durationMs
                        mediaSizeBytes = staged.length()
                        audioDurationSec = recordedVoice.durationSec.coerceAtLeast(1)
                        waveform = recordedVoice.waveform
                    }
                }

                repository.scheduleChatMessage(
                    conversationId = conversation.id,
                    partnerUid = partnerUid,
                    partnerName = partnerName,
                    text = captionText,
                    scheduledForMs = scheduledForMs,
                    delayLabel = delayLabel,
                    type = cleanType,
                    localMediaPath = stagedPath,
                    mediaMimeType = mediaMimeType,
                    mediaFileName = mediaFileName,
                    mediaDurationMs = mediaDurationMs,
                    mediaSizeBytes = mediaSizeBytes,
                    mediaWidth = mediaWidth,
                    mediaHeight = mediaHeight,
                    thumbnailData = thumbnailData,
                    audioDurationSec = audioDurationSec,
                    waveform = waveform,
                    msgIdOverride = schedId
                )
                CustomScheduleManager.scheduleCheckAt(context, scheduledForMs, "msg_$schedId")
                schedId
            }.onSuccess {
                showToast(successToast)
                onDone()
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
            _isActionBusy.value = false
        }
    }

    fun updateScheduledMessage(
        context: Context,
        msg: ScheduledMessage,
        newText: String,
        newScheduledForMs: Long,
        newDelayLabel: String,
        successToast: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching {
                repository.updateScheduledMessage(msg, newText, newScheduledForMs, newDelayLabel)
                CustomScheduleManager.scheduleCheckAt(context, newScheduledForMs, "msg_${msg.id}")
            }.onSuccess {
                showToast(successToast)
                onDone()
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
            _isActionBusy.value = false
        }
    }

    fun cancelScheduledMessage(msg: ScheduledMessage, toastMsg: String = "") {
        viewModelScope.launch {
            runCatching {
                repository.cancelScheduledMessage(msg.id, msg.localMediaPath)
                appContext?.let { CustomScheduleManager.cancelAlarmForItem(it, "msg_${msg.id}") }
            }
                .onSuccess { if (toastMsg.isNotBlank()) showToast(toastMsg) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun cancelScheduledMessage(msgId: String, toastMsg: String = "") {
        val existing = scheduledMessages.value.firstOrNull { it.id == msgId }
        if (existing != null) {
            cancelScheduledMessage(existing, toastMsg)
            return
        }
        viewModelScope.launch {
            runCatching {
                repository.cancelScheduledMessage(msgId)
                appContext?.let { CustomScheduleManager.cancelAlarmForItem(it, "msg_$msgId") }
            }
                .onSuccess { if (toastMsg.isNotBlank()) showToast(toastMsg) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun saveCustomReminder(
        context: Context,
        title: String,
        notes: String,
        category: String,
        remindAtMs: Long,
        successToast: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching {
                val remId = repository.saveCustomReminder(
                    title = title,
                    notes = notes,
                    category = category,
                    remindAtMs = remindAtMs
                )
                CustomScheduleManager.scheduleCheckAt(context, remindAtMs, "rem_$remId")
                remId
            }.onSuccess {
                showToast(successToast)
                onDone()
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
            _isActionBusy.value = false
        }
    }

    fun deleteCustomReminder(reminderId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteCustomReminder(reminderId) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun setAutoUpdateCheckEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setAutoUpdateCheckEnabled(enabled)
        }
    }

    fun dismissUpdateDialog() {
        _availableGithubUpdate.value = null
    }

    fun checkForGitHubUpdates(
        manual: Boolean,
        isNepali: Boolean = localPrefs.value.language == AppLanguage.NEPALI
    ) {
        if (_isCheckingGithubUpdate.value) return
        viewModelScope.launch {
            _isCheckingGithubUpdate.value = true
            val result = GitHubUpdateManager.fetchLatestRelease(
                currentVersionName = BuildConfig.VERSION_NAME,
                currentVersionCode = BuildConfig.VERSION_CODE
            )
            _isCheckingGithubUpdate.value = false
            result.onSuccess { release ->
                _latestGithubRelease.value = release
                if (release.isUpdateAvailable) {
                    _availableGithubUpdate.value = release
                } else if (manual) {
                    val msg = if (isNepali) {
                        "तपाईं पहिले नै नवीनतम संस्करण (v${BuildConfig.VERSION_NAME}) चलाउँदै हुनुहुन्छ।"
                    } else {
                        "You are already on the latest version (v${BuildConfig.VERSION_NAME})."
                    }
                    showToast(msg)
                }
            }.onFailure {
                if (manual) {
                    val msg = if (isNepali) {
                        "GitHub रिलीज जाँच गर्न सकिएन। ब्राउजरबाट प्रत्यक्ष डाउनलोड गर्नुहोस्।"
                    } else {
                        "Couldn't reach GitHub API right now. Tap Download Latest APK to open GitHub Releases."
                    }
                    showToast(msg)
                }
            }
        }
    }

    fun setDisappearingMediaDurationSec(durationSec: Long, toastText: String = "") {
        val clean = durationSec.coerceIn(0L, 31_536_000L)
        viewModelScope.launch {
            prefsRepository.setDisappearingMediaDurationSec(clean)
            if (_session.value.privateUser != null) {
                runCatching {
                    repository.updatePreferences(mapOf("disappearingMediaDurationSec" to clean))
                }.onFailure { err ->
                    showToast(extractReadableError(err))
                }
            }
            if (toastText.isNotBlank()) showToast(toastText)
        }
    }

    fun updateBooleanPreference(field: String, value: Boolean) {
        viewModelScope.launch {
            when (field) {
                "useBikramSambat" -> prefsRepository.setUseBikramSambat(value)
                "reducedMotion" -> prefsRepository.setReducedMotion(value)
                "showOnlineStatus" -> prefsRepository.setShowOnlineStatus(value)
            }
            if (_session.value.privateUser != null) {
                runCatching { repository.updatePreferences(mapOf(field to value)) }
                    .onFailure { err -> showToast(extractReadableError(err)) }
            }
        }
    }

    fun updateVisibility(visible: Boolean) {
        val status = if (visible) "visible" else "hidden"
        viewModelScope.launch {
            runCatching { repository.updatePreferences(mapOf("visibility" to status)) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun updateBannerData(bannerData: String, successToast: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching { repository.updateBannerData(bannerData) }
                .onSuccess { showToast(successToast) }
                .onFailure { err -> showToast(extractReadableError(err)) }
            _isActionBusy.value = false
        }
    }

    fun updateProfilePhotos(
        photoDataList: List<String>,
        successToast: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching { repository.updateProfilePhotos(photoDataList) }
                .onSuccess {
                    showToast(successToast)
                    onDone()
                }
                .onFailure { err -> showToast(extractReadableError(err)) }
            _isActionBusy.value = false
        }
    }

    fun addCustomInterest(rawInterest: String, successToast: String) {
        val clean = rawInterest.trim().take(32)
        if (clean.isBlank()) return
        val current = _session.value.publicProfile?.interests.orEmpty()
        if (current.any { it.equals(clean, ignoreCase = true) }) return
        viewModelScope.launch {
            runCatching { repository.updateInterests((current + clean).distinct().take(16)) }
                .onSuccess { showToast(successToast) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun removeInterest(interest: String) {
        val current = _session.value.publicProfile?.interests.orEmpty()
        viewModelScope.launch {
            runCatching { repository.updateInterests(current.filterNot { it == interest }) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun observePostReactions(postId: String): Flow<List<String>> =
        repository.observePostReactions(postId)

    fun togglePostReaction(postId: String, currentlyLiked: Boolean) {
        viewModelScope.launch {
            runCatching { repository.togglePostReaction(postId, currentlyLiked) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun createCulturePost(
        thoughtText: String,
        imageData: String,
        culturalTag: String,
        postType: String = "THOUGHT",
        pollOptions: List<String> = emptyList(),
        scheduledAt: Timestamp? = null,
        successToast: String,
        onDone: () -> Unit = {}
    ) {
        val author = _session.value.publicProfile ?: return
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching {
                repository.createCulturePost(
                    author = author,
                    thoughtText = thoughtText,
                    imageData = imageData,
                    culturalTag = culturalTag,
                    postType = postType,
                    pollOptions = pollOptions,
                    scheduledAt = scheduledAt
                )
            }.onSuccess {
                showToast(successToast)
                onDone()
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
            _isActionBusy.value = false
        }
    }

    fun observePollVotes(postId: String): Flow<List<PollVote>> =
        repository.observePollVotes(postId)

    fun voteOnPoll(postId: String, optionIndex: Int) {
        viewModelScope.launch {
            runCatching { repository.voteOnPoll(postId, optionIndex) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun generateOrRotateInviteCode(successToast: String) {
        val myPublic = _session.value.publicProfile ?: return
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching { repository.generateOrRotateInviteCode(myPublic) }
                .onSuccess { code -> showToast("$successToast: $code") }
                .onFailure { err -> showToast(extractReadableError(err)) }
            _isActionBusy.value = false
        }
    }

    fun redeemInviteCode(
        rawCode: String,
        activeOutgoingErrorMsg: String,
        onSuccessDone: () -> Unit = {}
    ) {
        val myPublic = _session.value.publicProfile ?: return
        val isNepali = localPrefs.value.language == AppLanguage.NEPALI
        if (hasFixedMatch.value) {
            val partnerName = activeMatchLock.value?.partnerName.orEmpty().ifBlank { "your match" }
            val msg = if (isNepali) {
                "$partnerName सँग फिक्स म्याच सक्रिय छ। नयाँ चासो पठाउन पहिले अनम्याच गर्नुहोस्।"
            } else {
                "Fixed Match active with $partnerName. End your current match before sending a new interest."
            }
            showToast(msg)
            return
        }
        val outgoing = (outgoingRequests.value as? UiState.Success)?.data.orEmpty()
        if (outgoing.any { it.status == "PENDING" }) {
            showToast(activeOutgoingErrorMsg)
            return
        }
        val cooldownMs = dailyCooldownRemainingMs()
        if (cooldownMs > 0L) {
            val waitLabel = InterestQuotaHelper.formatCooldownDuration(cooldownMs, isNepali)
            val msg = if (isNepali) {
                "दैनिक १ चासो सीमा सक्रिय छ। अर्को चासो $waitLabel पछि पठाउनुहोस्।"
            } else {
                "Daily 1-interest limit reached. Next interest available in $waitLabel."
            }
            showToast(msg)
            return
        }
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching {
                val activeId = _session.value.privateUser?.activeOutgoingRequestId.orEmpty()
                if (activeId.isNotBlank()) {
                    repository.clearResolvedOutgoingRequest()
                }
                repository.redeemInviteCodeAndSendRequest(rawCode, myPublic)
            }.onSuccess { target ->
                onSuccessDone()
                _interestSentTarget.value = target
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
            _isActionBusy.value = false
        }
    }

    fun deleteCulturePost(postId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteCulturePost(postId) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun saveOrUpdateNote(
        existingNoteId: String?,
        title: String,
        noteText: String,
        sourcePostId: String = "",
        sourceAuthorName: String = "",
        sourceExcerpt: String = "",
        imageData: String = "",
        successToast: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching {
                repository.saveOrUpdateNote(
                    existingNoteId = existingNoteId,
                    title = title,
                    noteText = noteText,
                    sourcePostId = sourcePostId,
                    sourceAuthorName = sourceAuthorName,
                    sourceExcerpt = sourceExcerpt,
                    imageData = imageData
                )
            }.onSuccess {
                showToast(successToast)
                onDone()
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
            _isActionBusy.value = false
        }
    }

    fun deleteSavedNote(noteId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteSavedNote(noteId) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun observePublicProfileFlow(uid: String): Flow<PublicProfile?> =
        repository.observePublicProfile(uid)
            .catch { err ->
                Log.w(TAG, "profile presence observe error for $uid: ${err.message}")
                emit(null)
            }

    fun setOnlinePresence(onlineNow: Boolean) {
        if (_session.value.publicProfile == null) return
        if (onlineNow && !localPrefs.value.showOnlineStatus) return
        viewModelScope.launch {
            repository.updateOnlinePresence(onlineNow)
        }
    }

    fun saveOrUpdateTodoItem(
        existingTodoId: String?,
        title: String,
        notes: String,
        category: String,
        priority: String,
        dueDateLabel: String,
        completed: Boolean = false,
        successToast: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching {
                repository.saveOrUpdateTodoItem(
                    existingTodoId = existingTodoId,
                    title = title,
                    notes = notes,
                    category = category,
                    priority = priority,
                    dueDateLabel = dueDateLabel,
                    completed = completed
                )
            }.onSuccess {
                showToast(successToast)
                onDone()
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
            _isActionBusy.value = false
        }
    }

    fun toggleTodoCompleted(todoId: String, completed: Boolean) {
        viewModelScope.launch {
            runCatching { repository.toggleTodoCompleted(todoId, completed) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun deleteTodoItem(todoId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteTodoItem(todoId) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun searchHeritagePlaces(query: String, isNepali: Boolean) {
        val profile = _session.value.publicProfile
        val cityHint = profile?.district?.takeIf { it.isNotBlank() } ?: "Kathmandu Valley"
        val coords = if (profile != null && profile.locationSharingEnabled && profile.approxLat != 0.0 && profile.approxLng != 0.0) {
            profile.approxLat to profile.approxLng
        } else {
            coordsForDistrict(cityHint)
        }

        // 1. Instant cached or pre-indexed curated hit for sub-10ms responsiveness
        val cached = mapsService.getCachedPlacesResult(query, cityHint, isNepali)
        if (cached != null) {
            heritageSearchJob?.cancel()
            _culturePlacesState.value = UiState.Success(cached)
            return
        }
        val instant = mapsService.buildInstantPlacesResult(query, cityHint, isNepali)
        _culturePlacesState.value = UiState.Success(instant)

        // 2. Non-blocking background live Maps grounding upgrade
        heritageSearchJob?.cancel()
        heritageSearchJob = viewModelScope.launch {
            val res = mapsService.discoverNepaliPlaces(
                query = query,
                cityHint = cityHint,
                latitude = coords.first,
                longitude = coords.second,
                isNepali = isNepali
            )
            res.onSuccess { grounded ->
                if (grounded.places.isNotEmpty() || grounded.summaryText.isNotBlank()) {
                    _culturePlacesState.value = UiState.Success(grounded)
                }
            }
        }
    }

    fun setActivityFilter(activityId: String?) {
        _selectedActivityFilter.value = if (_selectedActivityFilter.value == activityId) null else activityId
    }

    fun updateLocationAndPrivacy(
        locationSharingEnabled: Boolean,
        coarseLat: Double,
        coarseLng: Double,
        province: String,
        district: String,
        publicLocationLabel: String,
        successToast: String
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching {
                repository.updateLocationAndPrivacy(
                    locationSharingEnabled = locationSharingEnabled,
                    coarseLat = coarseLat,
                    coarseLng = coarseLng,
                    province = province,
                    district = district,
                    publicLocationLabel = publicLocationLabel
                )
            }.onSuccess {
                showToast(successToast)
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
            _isActionBusy.value = false
        }
    }

    fun updateVibeActivitiesAndQuestion(
        currentVibeId: String? = null,
        favoriteActivities: List<String>? = null,
        dailyQuestionAnswer: String? = null,
        successToast: String
    ) {
        viewModelScope.launch {
            runCatching {
                repository.updateVibeActivitiesAndQuestion(
                    currentVibeId = currentVibeId,
                    favoriteActivities = favoriteActivities,
                    dailyQuestionAnswer = dailyQuestionAnswer
                )
            }.onSuccess {
                showToast(successToast)
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
        }
    }

    fun generateHangoutPlan(
        city: String,
        budgetNpr: Int,
        groupSize: Int,
        durationLabel: String,
        preferredActivities: List<String>,
        isNepali: Boolean,
        forceFreshVariation: Boolean = false
    ) {
        val profile = _session.value.publicProfile
        val targetCity = city.ifBlank { profile?.district ?: "Kathmandu" }
        val coords = if (profile != null && profile.locationSharingEnabled && profile.approxLat != 0.0 && profile.approxLng != 0.0) {
            profile.approxLat to profile.approxLng
        } else {
            coordsForDistrict(targetCity)
        }
        // Instant sub-10ms local/cached grounded plan so there is zero waiting or spinner lock!
        val instantPlan = mapsService.buildInstantHangoutItinerary(
            city = targetCity,
            budgetNpr = budgetNpr,
            groupSize = groupSize,
            durationLabel = durationLabel,
            preferredActivities = preferredActivities,
            isNepali = isNepali,
            forceFreshVariation = forceFreshVariation
        )
        _hangoutPlannerState.value = UiState.Success(instantPlan)

        // Optional background Gemini AI enhancement
        hangoutAiJob?.cancel()
        hangoutAiJob = viewModelScope.launch {
            _isHangoutAiEnhancing.value = true
            runCatching {
                val aiPlan = mapsService.enhanceItineraryWithGemini(
                    city = targetCity,
                    budgetNpr = budgetNpr,
                    groupSize = groupSize,
                    durationLabel = durationLabel,
                    preferredActivities = preferredActivities,
                    latitude = coords.first,
                    longitude = coords.second,
                    isNepali = isNepali
                )
                if (aiPlan != null && aiPlan.stops.isNotEmpty()) {
                    _hangoutPlannerState.value = UiState.Success(aiPlan)
                }
            }
            _isHangoutAiEnhancing.value = false
        }
    }

    fun swapHangoutStopWithAlternative(stepNumber: Int) {
        val current = (_hangoutPlannerState.value as? UiState.Success)?.data ?: return
        val updatedStops = current.stops.map { stop ->
            if (stop.stepNumber == stepNumber && stop.backupAlternative.isNotBlank()) {
                val oldPlace = stop.placeName
                val newPlace = stop.backupAlternative
                stop.copy(
                    placeName = newPlace,
                    backupAlternative = oldPlace,
                    mapsUri = "https://www.google.com/maps/search/?api=1&query=${android.net.Uri.encode("$newPlace, ${current.city}, Nepal")}"
                )
            } else {
                stop
            }
        }
        _hangoutPlannerState.value = UiState.Success(current.copy(stops = updatedStops))
    }

    fun saveCurrentHangoutPlan(itinerary: HangoutItinerary, successToast: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching { repository.saveHangoutPlan(itinerary) }
                .onSuccess { showToast(successToast) }
                .onFailure { err -> showToast(extractReadableError(err)) }
            _isActionBusy.value = false
        }
    }

    fun deleteSavedHangoutPlan(planId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteHangoutPlan(planId) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun sendMeetupInvitation(
        conversationId: String,
        recipientUid: String,
        recipientName: String,
        planTitle: String,
        city: String,
        proposedDateLabel: String,
        estimatedBudgetNpr: Int,
        stopsPreview: List<String>,
        successToast: String
    ) {
        val myName = _session.value.publicProfile?.displayName ?: "Member"
        viewModelScope.launch {
            runCatching {
                repository.sendMeetupInvitation(
                    conversationId = conversationId,
                    senderName = myName,
                    recipientUid = recipientUid,
                    recipientName = recipientName,
                    planTitle = planTitle,
                    city = city,
                    proposedDateLabel = proposedDateLabel,
                    estimatedBudgetNpr = estimatedBudgetNpr,
                    stopsPreview = stopsPreview
                )
            }.onSuccess {
                showToast(successToast)
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
        }
    }

    fun respondToMeetupInvitation(inviteId: String, accepted: Boolean, toastMsg: String) {
        viewModelScope.launch {
            runCatching { repository.respondToMeetupInvitation(inviteId, accepted) }
                .onSuccess { showToast(toastMsg) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun observeTogetherMemories(conversationId: String): Flow<List<TogetherMemory>> =
        repository.observeTogetherMemories(conversationId)

    fun addTogetherMemory(
        conversationId: String,
        memberUids: List<String>,
        title: String,
        noteText: String,
        imageData: String,
        milestoneTag: String,
        successToast: String,
        onDone: () -> Unit = {}
    ) {
        val myName = _session.value.publicProfile?.displayName ?: "Member"
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching {
                repository.addTogetherMemory(
                    conversationId = conversationId,
                    authorName = myName,
                    memberUids = memberUids,
                    title = title,
                    noteText = noteText,
                    imageData = imageData,
                    milestoneTag = milestoneTag
                )
            }.onSuccess {
                showToast(successToast)
                onDone()
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
            _isActionBusy.value = false
        }
    }

    fun deleteTogetherMemory(conversationId: String, memoryId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteTogetherMemory(conversationId, memoryId) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun sendSecretCompliment(
        recipientUid: String,
        complimentKey: String,
        complimentText: String,
        successToast: String
    ) {
        val myProfile = _session.value.publicProfile ?: return
        viewModelScope.launch {
            runCatching {
                repository.sendSecretCompliment(
                    senderProfile = myProfile,
                    recipientUid = recipientUid,
                    complimentKey = complimentKey,
                    complimentText = complimentText
                )
            }.onSuccess {
                showToast(successToast)
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
        }
    }

    fun startAudioCall(
        conversationId: String,
        calleeUid: String,
        calleeName: String,
        calleePhoto: String
    ) {
        val myProfile = _session.value.publicProfile ?: return
        val existingCall = activeCallSession.value
        if (existingCall != null && (existingCall.status == "RINGING" || existingCall.status == "ACCEPTED")) {
            return
        }
        val autoEnabled = localPrefs.value.callAutoApproveEnabled
        val autoDelay = localPrefs.value.callAutoApproveDelaySec
        viewModelScope.launch {
            runCatching {
                repository.startAudioCall(
                    conversationId = conversationId,
                    callerName = myProfile.displayName,
                    callerPhoto = myProfile.photoDataList.firstOrNull().orEmpty(),
                    calleeUid = calleeUid,
                    calleeName = calleeName,
                    calleePhoto = calleePhoto,
                    autoApproveEnabled = autoEnabled,
                    autoApproveDelaySec = autoDelay
                )
            }.onFailure { err ->
                showToast(extractReadableError(err))
            }
        }
    }

    fun approveCallSide(callId: String, isCaller: Boolean) {
        viewModelScope.launch {
            runCatching { repository.approveCallSide(callId, isCaller) }
                .onFailure { err -> showToast(extractReadableError(err)) }
        }
    }

    fun acceptIncomingCall(callId: String) {
        approveCallSide(callId, isCaller = false)
    }

    fun declineOrEndCall(callId: String, newStatus: String = "ENDED") {
        viewModelScope.launch {
            runCatching { repository.updateCallStatus(callId, newStatus) }
                .onFailure { err -> Log.w(TAG, "endCall error: ${err.message}") }
        }
    }

    fun transmitCallAudioChunk(callSession: CallSession, base64Chunk: String, seq: Int) {
        viewModelScope.launch {
            repository.transmitAcceptedCallAudioChunk(callSession, base64Chunk, seq)
        }
    }

    fun buildExportData(): ExportUserData {
        val priv = _session.value.privateUser
        val pub = _session.value.publicProfile
        val outList = (outgoingRequests.value as? UiState.Success)?.data.orEmpty()
        val inList = (incomingRequests.value as? UiState.Success)?.data.orEmpty()
        val convList = (conversations.value as? UiState.Success)?.data.orEmpty()
        val notes = (savedNotes.value as? UiState.Success)?.data.orEmpty()
        return ExportUserData(
            uid = priv?.uid ?: currentUserId,
            displayName = priv?.displayName ?: pub?.displayName.orEmpty(),
            gender = priv?.gender.orEmpty(),
            age = priv?.age ?: 0,
            dateOfBirthPrivate = priv?.dateOfBirthPrivate.orEmpty(),
            province = pub?.province.orEmpty(),
            district = pub?.district.orEmpty(),
            municipality = pub?.municipality.orEmpty(),
            culturalBadge = pub?.culturalBadge.orEmpty(),
            bio = pub?.bio.orEmpty(),
            lookingFor = pub?.lookingFor.orEmpty(),
            interests = pub?.interests.orEmpty(),
            prompts = pub?.prompts.orEmpty(),
            outgoingRequestsCount = outList.size,
            incomingRequestsCount = inList.size,
            activeConversationsCount = convList.size,
            savedNotes = notes
        )
    }

    fun buildExportJson(): String = DataExportHelper.toJson(buildExportData())

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isActionBusy.value = true
            runCatching { repository.deleteAccountData() }
                .onSuccess { onDeleted() }
                .onFailure { err -> showToast(extractReadableError(err)) }
            _isActionBusy.value = false
        }
    }

    suspend fun loadPublicProfile(uid: String): PublicProfile? =
        runCatching { repository.getPublicProfile(uid) }.getOrNull()

    suspend fun searchUserById(rawUid: String, isNepali: Boolean): Result<PublicProfile> {
        val cleanUid = rawUid.trim()
        if (cleanUid.length < 6) {
            return Result.failure(
                IllegalArgumentException(
                    if (isNepali) "कृपया मान्य प्रयोगकर्ता ID राख्नुहोस्।" else "Please enter a valid User ID."
                )
            )
        }
        if (cleanUid == currentUserId) {
            return Result.failure(
                IllegalArgumentException(
                    if (isNepali) "यो तपाईंको आफ्नै प्रयोगकर्ता ID हो।" else "That is your own User ID."
                )
            )
        }
        val profile = runCatching { repository.getPublicProfile(cleanUid) }.getOrNull()
            ?: return Result.failure(
                NoSuchElementException(
                    if (isNepali) "यो ID सँग मिल्ने सक्रिय प्रोफाइल भेटिएन।" else "No active profile found with that User ID."
                )
            )
        val myGender = _session.value.privateUser?.gender.orEmpty()
        if (myGender.isNotBlank() && profile.gender.equals(myGender, ignoreCase = true)) {
            return Result.failure(
                IllegalStateException(
                    if (isNepali) "नियम अनुसार विपरीत लिङ्गका सदस्यहरू मात्र खोज्न सकिन्छ।" else "Eligibility policy allows connecting with members of the opposite gender."
                )
            )
        }
        return Result.success(profile)
    }

    private fun coordsForDistrict(district: String): Pair<Double, Double> {
        val city = LocationServiceHelper.cityForDistrictOrName(district)
        return city.lat to city.lng
    }

    private fun sanitizeMediaUploadError(
        raw: String?,
        mediaType: String,
        isNepali: Boolean
    ): String {
        return MeroUserErrorSanitizer.sanitizeMediaError(raw, mediaType, isNepali)
    }

    private fun extractReadableError(error: Throwable): String {
        val isNe = localPrefs.value.language == AppLanguage.NEPALI
        val fs = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        val raw = fs?.localizedMessage ?: error.localizedMessage
        return MeroUserErrorSanitizer.sanitizeGeneralError(raw, isNe)
    }

    private companion object {
        const val TAG = "MainVM"
    }
}

object MeroUserErrorSanitizer {
    private val INTERNAL_BACKEND_MARKERS = listOf(
        "firestore", "firebase", "storage", "bucket", "chunk",
        "object does not exist", "404", "console", "database",
        "permission_denied", "insufficient permissions", "grpc",
        "collection", "documentreference", "cloud"
    )

    fun containsInternalBackendDetails(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        val lower = raw.lowercase()
        return INTERNAL_BACKEND_MARKERS.any { lower.contains(it) }
    }

    fun sanitizeMediaError(raw: String?, mediaType: String, isNepali: Boolean): String {
        val lower = raw.orEmpty().lowercase()
        return when {
            lower.contains("20 mb") || (lower.contains("under 20") && lower.contains("mb")) -> {
                when (mediaType) {
                    "VIDEO" -> if (isNepali) "२० MB भन्दा सानो भिडियो क्लिप छान्नुहोस्।" else "Choose a video clip under 20 MB."
                    "IMAGE" -> if (isNepali) "२० MB भन्दा सानो फोटो छान्नुहोस्।" else "Choose a photo under 20 MB."
                    "STICKER" -> if (isNepali) "२० MB भन्दा सानो स्टिकर फाइल छान्नुहोस्।" else "Choose a sticker file under 20 MB."
                    else -> if (isNepali) "२० MB भन्दा सानो फाइल छान्नुहोस्।" else "Choose a file under 20 MB."
                }
            }
            containsInternalBackendDetails(raw) || raw.isNullOrBlank() -> {
                when (mediaType) {
                    "VIDEO" -> if (isNepali) "भिडियो पठाउन सकिएन। कृपया २० MB भित्रको भिडियो छान्नुहोस् वा इन्टरनेट जाँच गर्नुहोस्।" else "Could not send video. Choose a video clip under 20 MB and check your connection."
                    "DOCUMENT" -> if (isNepali) "फाइल पठाउन सकिएन। कृपया २० MB भित्रको फाइल छान्नुहोस् वा इन्टरनेट जाँच गर्नुहोस्।" else "Could not send document. Choose a file under 20 MB and check your connection."
                    "STICKER" -> if (isNepali) "स्टिकर पठाउन सकिएन। कृपया मान्य PNG, WEBP वा GIF स्टिकर छान्नुहोस्।" else "Could not send sticker. Choose a valid PNG, WEBP, or GIF file."
                    else -> if (isNepali) "फोटो पठाउन सकिएन। कृपया इन्टरनेट जाँच गरी पुनः प्रयास गर्नुहोस्।" else "Could not send photo. Please check your connection and retry."
                }
            }
            else -> raw
        }
    }

    fun sanitizeGeneralError(raw: String?, isNepali: Boolean): String {
        if (raw.isNullOrBlank() || containsInternalBackendDetails(raw)) {
            return if (isNepali) {
                "कार्य पूरा गर्न सकिएन। कृपया इन्टरनेट जाँच गरी पुनः प्रयास गर्नुहोस्।"
            } else {
                "Could not complete action. Please check your connection and try again."
            }
        }
        return raw
    }
}
