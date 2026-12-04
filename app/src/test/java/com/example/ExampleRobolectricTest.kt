package com.example

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.LocalAppPreferences
import com.example.core.designsystem.MeroMayaluTheme
import com.example.core.designsystem.MeroUiStyle
import com.example.core.domain.CallSession
import com.example.core.domain.ChatMessage
import com.example.core.domain.Conversation
import com.example.core.domain.CustomEventReminder
import com.example.core.domain.PublicProfile
import com.example.core.domain.ScheduledMessage
import com.example.core.domain.UiState
import com.example.core.localization.AppLanguage
import com.example.core.media.DisappearingMediaPresets
import com.example.core.util.DisplayRefreshInfo
import com.example.core.util.MediaHelper
import com.example.feature.call.MutualConsentCallOverlay
import com.example.feature.chat.ChatScreen
import com.example.core.localization.AppStrings
import com.example.core.update.GitHubUpdateManager
import com.example.feature.discovery.DiscoveryScreen
import com.example.feature.main.DiscoverySubTab
import com.example.feature.profile.FirstDayCommunityDisclaimerDialog
import com.example.feature.profile.SettingsScreen
import com.example.feature.reminders.CustomRemindersModal
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private val composeTestRule = createComposeRule()

    private val registerActivityRule = object : TestWatcher() {
        override fun starting(description: Description) {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val shadowPm = Shadows.shadowOf(context.packageManager)
            val component = ComponentName(context, ComponentActivity::class.java)
            shadowPm.addActivityIfNotPresent(component).apply {
                exported = true
            }
            shadowPm.addIntentFilterForActivity(
                component,
                IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            )
        }
    }

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(registerActivityRule).around(composeTestRule)

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Mero Mayalu", appName)
    }

    @Test
    fun `decodeUprightDimensions preserves portrait and landscape natural dimensions`() {
        val portraitBmp = Bitmap.createBitmap(120, 240, Bitmap.Config.ARGB_8888)
        val portraitBytes = ByteArrayOutputStream().use {
            portraitBmp.compress(Bitmap.CompressFormat.PNG, 100, it)
            it.toByteArray()
        }
        assertEquals(120 to 240, MediaHelper.decodeUprightDimensions(portraitBytes))

        val landscapeBmp = Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888)
        val landscapeBytes = ByteArrayOutputStream().use {
            landscapeBmp.compress(Bitmap.CompressFormat.PNG, 100, it)
            it.toByteArray()
        }
        assertEquals(320 to 180, MediaHelper.decodeUprightDimensions(landscapeBytes))
    }

    @Test
    fun `settings privacy disappearing media picker supports all presets and custom duration`() {
        var selectedDurationSec = -1L

        composeTestRule.setContent {
            MeroMayaluTheme {
                SettingsScreen(
                    language = AppLanguage.ENGLISH,
                    localPrefs = LocalAppPreferences(language = AppLanguage.ENGLISH),
                    privateUser = null,
                    blockedUsers = emptyList(),
                    buildExportData = { error("Not invoked in this test") },
                    onBack = {},
                    onSelectLanguage = {},
                    onSelectThemeCatalog = {},
                    onSelectFontCatalog = {},
                    onSelectThemeMode = {},
                    onToggleAppLock = {},
                    onToggleBoolean = { _, _ -> },
                    onToggleVisibility = {},
                    onUnblockUser = {},
                    onExportSuccessToast = {},
                    onSignOut = {},
                    onDeleteAccount = {},
                    onSelectDisappearingMediaDuration = { sec -> selectedDurationSec = sec }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_disappearing_media_row")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        DisappearingMediaPresets.ALL.forEach { preset ->
            composeTestRule.onNodeWithTag("disappearing_preset_${preset.id}").assertExists()
        }
        composeTestRule.onNodeWithTag("disappearing_preset_custom").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Validation on invalid custom amount
        composeTestRule.onNodeWithTag("custom_disappearing_amount_input")
            .performScrollTo()
            .performTextReplacement("0")
        composeTestRule.onNodeWithTag("disappearing_apply_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Enter 1 or greater.")
            .performScrollTo()
            .assertIsDisplayed()

        // Valid custom duration: 45 Hours -> 162000s
        composeTestRule.onNodeWithTag("custom_disappearing_amount_input")
            .performScrollTo()
            .performTextReplacement("45")
        composeTestRule.onNodeWithTag("custom_disappearing_unit_hours")
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithTag("disappearing_apply_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(45L * 3600L, selectedDurationSec)
    }

    @Test
    fun `chatScreen renders aspect-preserved media, full video duration, voice seek and speed, download and disappearing banner`() {
        val sampleBmp = Bitmap.createBitmap(160, 280, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        sampleBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        val sampleDataUri = "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)

        val nowSec = System.currentTimeMillis() / 1000L
        val conversation = Conversation(
            id = "conv_1",
            memberUids = listOf("u_me", "u_partner"),
            userAId = "u_me",
            userAName = "Aarav",
            userBId = "u_partner",
            userBName = "Srijana",
            status = "ACTIVE"
        )
        val messages = listOf(
            ChatMessage(
                id = "img1",
                senderUid = "u_partner",
                memberUids = listOf("u_me", "u_partner"),
                type = "IMAGE",
                mediaData = sampleDataUri,
                mediaWidth = 1080,
                mediaHeight = 1920,
                disappearingDurationSec = 900L,
                expiresAt = Timestamp(nowSec + 800L, 0),
                createdAt = Timestamp(nowSec - 100L, 0)
            ),
            ChatMessage(
                id = "vid1",
                senderUid = "u_partner",
                memberUids = listOf("u_me", "u_partner"),
                type = "VIDEO",
                thumbnailData = sampleDataUri,
                mediaWidth = 1920,
                mediaHeight = 1080,
                mediaDurationMs = 125_000L,
                audioDurationSec = 125,
                createdAt = Timestamp(nowSec - 50L, 0)
            ),
            ChatMessage(
                id = "voc1",
                senderUid = "u_me",
                memberUids = listOf("u_me", "u_partner"),
                type = "VOICE",
                mediaDurationMs = 92_000L,
                audioDurationSec = 92,
                createdAt = Timestamp(nowSec - 10L, 0)
            )
        )

        composeTestRule.setContent {
            MeroMayaluTheme {
                ChatScreen(
                    currentUid = "u_me",
                    language = AppLanguage.ENGLISH,
                    conversationFlow = flowOf(conversation),
                    messagesFlow = flowOf(messages),
                    rawMessagesFlow = flowOf(messages),
                    onBack = {},
                    onViewPartnerProfile = {},
                    onSendText = { _, _ -> },
                    onSendVoice = { _, _ -> },
                    onDeleteMessage = { _, _ -> },
                    onToggleMute = {},
                    onBlockPartner = {},
                    onReportPartner = {},
                    onShowError = {},
                    activeDisappearingDurationSec = 900L
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_disappearing_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_messages_list").performScrollToNode(hasTestTag("chat_bubble_img1"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_bubble_img1").assertExists()
        composeTestRule.onNodeWithTag("chat_open_photo_img1").assertExists()
        composeTestRule.onNodeWithTag("media_download_btn_img1").assertExists()

        composeTestRule.onNodeWithTag("chat_messages_list").performScrollToNode(hasTestTag("chat_bubble_vid1"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_play_video_vid1").assertExists()
        composeTestRule.onNodeWithText("2:05").assertExists()

        composeTestRule.onNodeWithTag("chat_messages_list").performScrollToNode(hasTestTag("chat_bubble_voc1"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("voice_play_voc1").assertExists()
        composeTestRule.onNodeWithTag("voice_seek_voc1").assertExists()
        composeTestRule.onNodeWithTag("voice_speed_voc1").assertExists()
        composeTestRule.onNodeWithText("1x").assertExists()
        composeTestRule.onNodeWithText("0:00 / 1:32").assertExists()
        composeTestRule.onNodeWithTag("media_download_btn_voc1").assertExists()
        assertTrue(true)
    }

    @Test
    fun `firstDayCommunityDisclaimerDialog renders v71Elite rules and triggers accept`() {
        var accepted = false
        composeTestRule.setContent {
            MeroMayaluTheme {
                FirstDayCommunityDisclaimerDialog(
                    language = AppLanguage.ENGLISH,
                    onAccept = { accepted = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(AppStrings.English.disclaimerTitle).assertIsDisplayed()
        composeTestRule.onNodeWithTag("disclaimer_accept_button").performClick()
        assertTrue(accepted)
    }

    @Test
    fun `settingsScreen renders v71Elite github update section and triggers actions`() {
        var checkedGithub = false
        var downloadedUrl = ""
        var openedWhatsNew = false
        composeTestRule.setContent {
            MeroMayaluTheme {
                SettingsScreen(
                    language = AppLanguage.ENGLISH,
                    localPrefs = LocalAppPreferences(language = AppLanguage.ENGLISH),
                    privateUser = null,
                    blockedUsers = emptyList(),
                    buildExportData = { error("Not invoked in this test") },
                    onBack = {},
                    onSelectLanguage = {},
                    onSelectThemeCatalog = {},
                    onSelectFontCatalog = {},
                    onSelectThemeMode = {},
                    onToggleAppLock = {},
                    onToggleBoolean = { _, _ -> },
                    onToggleVisibility = {},
                    onUnblockUser = {},
                    onExportSuccessToast = {},
                    onSignOut = {},
                    onDeleteAccount = {},
                    onCheckGithubUpdates = { checkedGithub = true },
                    onDownloadLatestFromGithub = { downloadedUrl = it },
                    onOpenDisclaimerWhatsNew = { openedWhatsNew = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(AppStrings.English.appUpdatesSectionTitle).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_check_github_updates").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_download_latest_github").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("settings_view_whats_new").performScrollTo().performClick()
        assertTrue(checkedGithub)
        assertEquals(
            "https://github.com/newu2040-beep/Mero-mayalu-/releases/tag/debug-apk-build-1-1",
            downloadedUrl
        )
        assertTrue(openedWhatsNew)
    }

    @Test
    fun `githubUpdateManager parses real release JSON and detects newer APK asset`() {
        val jsonNewer = """
            {
              "tag_name": "debug-apk-build-15-1",
              "name": "Mero Mayalu v7.2 Elite",
              "body": "Faster discovery & stability updates",
              "html_url": "https://github.com/newu2040-beep/Mero-mayalu-/releases/tag/debug-apk-build-15-1",
              "published_at": "2026-12-01T10:00:00Z",
              "assets": [
                {
                  "name": "app-debug.apk",
                  "browser_download_url": "https://github.com/newu2040-beep/Mero-mayalu-/releases/download/debug-apk-build-15-1/app-debug.apk",
                  "size": 31457280
                }
              ]
            }
        """.trimIndent()
        val parsedNewer = GitHubUpdateManager.parseReleaseJson(
            rawJson = jsonNewer,
            currentVersionName = "7.1 Elite",
            currentVersionCode = 10
        )
        assertTrue(parsedNewer.isUpdateAvailable)
        assertEquals("v7.2 Elite", parsedNewer.latestVersionLabel)
        assertEquals(
            "https://github.com/newu2040-beep/Mero-mayalu-/releases/download/debug-apk-build-15-1/app-debug.apk",
            parsedNewer.apkDownloadUrl
        )
        assertEquals(31457280L, parsedNewer.apkSizeBytes)
    }

    @Test
    fun `customRemindersModal creates custom delay reminder and deletes existing reminder`() {
        var createdTitle = ""
        var createdCategory = ""
        var createdAtMs = 0L
        var deletedId = ""
        val existing = listOf(
            CustomEventReminder(
                id = "rem_10",
                title = "Evening Chai Call",
                notes = "Talk about hobbies",
                category = "Call",
                remindAtMs = System.currentTimeMillis() + 900_000L,
                triggered = false
            )
        )

        composeTestRule.setContent {
            MeroMayaluTheme {
                CustomRemindersModal(
                    language = AppLanguage.ENGLISH,
                    reminders = existing,
                    isBusy = false,
                    hapticEnabled = false,
                    onCreateReminder = { title, _, cat, atMs, onDone ->
                        createdTitle = title
                        createdCategory = cat
                        createdAtMs = atMs
                        onDone()
                    },
                    onDeleteReminder = { deletedId = it },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("custom_reminders_modal").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reminder_title_input").performScrollTo().performTextReplacement("Patan Sunset Walk")
        composeTestRule.onNodeWithTag("reminder_category_Special").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("reminder_mode_custom").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("reminder_custom_amount_input").performScrollTo().performTextReplacement("2")
        composeTestRule.onNodeWithTag("reminder_custom_unit_hours").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("save_custom_reminder_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("Patan Sunset Walk", createdTitle)
        assertEquals("Special", createdCategory)
        assertTrue(createdAtMs > System.currentTimeMillis() + 3_600_000L)

        composeTestRule.onNodeWithTag("delete_reminder_rem_10").performScrollTo().performClick()
        assertEquals("rem_10", deletedId)
    }

    @Test
    fun `chatScreen supports scheduled message queue, custom schedule dialog, and fixed match unmatch`() {
        var cancelledSchedId = ""
        var scheduledMsgText = ""
        var scheduledDelayLabel = ""
        var unmatchedPartnerName = ""

        val conv = Conversation(
            id = "conv_match",
            memberUids = listOf("u_me", "u_partner"),
            userAId = "u_me",
            userAName = "Aarav",
            userBId = "u_partner",
            userBName = "Srijana",
            status = "ACTIVE"
        )
        val pendingSched = ScheduledMessage(
            id = "sched_99",
            conversationId = "conv_match",
            partnerUid = "u_partner",
            partnerName = "Srijana",
            text = "Good morning Srijana!",
            scheduledForMs = System.currentTimeMillis() + 600_000L,
            delayLabel = "10 min",
            status = "PENDING"
        )

        composeTestRule.setContent {
            MeroMayaluTheme {
                ChatScreen(
                    currentUid = "u_me",
                    language = AppLanguage.ENGLISH,
                    conversationFlow = flowOf(conv),
                    messagesFlow = flowOf(emptyList()),
                    rawMessagesFlow = flowOf(emptyList()),
                    onBack = {},
                    onViewPartnerProfile = {},
                    onSendText = { _, _ -> },
                    onSendVoice = { _, _ -> },
                    onDeleteMessage = { _, _ -> },
                    onToggleMute = {},
                    onBlockPartner = {},
                    onReportPartner = {},
                    onShowError = {},
                    hasFixedMatch = true,
                    scheduledMessages = listOf(pendingSched),
                    onScheduleMessage = { _, txt, _, label, onDone ->
                        scheduledMsgText = txt
                        scheduledDelayLabel = label
                        onDone()
                    },
                    onCancelScheduledMessage = { cancelledSchedId = it },
                    onUnmatchPartner = { _, partnerName -> unmatchedPartnerName = partnerName }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_scheduled_queue").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cancel_scheduled_msg_sched_99").performClick()
        assertEquals("sched_99", cancelledSchedId)

        // Schedule a custom-delay message
        composeTestRule.onNodeWithTag("chat_schedule_message_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("schedule_message_text_input").performScrollTo().performTextReplacement("Tea at 5 PM?")
        composeTestRule.onNodeWithTag("schedule_mode_custom").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("schedule_custom_amount_input").performScrollTo().performTextReplacement("20")
        composeTestRule.onNodeWithTag("confirm_schedule_message_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("Tea at 5 PM?", scheduledMsgText)
        assertTrue(scheduledDelayLabel.contains("20"))

        // Unmatch via overflow menu -> confirmation dialog
        composeTestRule.onNodeWithTag("chat_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_menu_unmatch").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_unmatch_button").performClick()
        assertEquals("Srijana", unmatchedPartnerName)
    }

    @Test
    fun `mutualConsentCallOverlay shows dual approval pills, auto approve countdown, and triggers callee approval`() {
        var approvedCallId = ""
        var approvedIsCaller: Boolean? = null
        val ringingCall = CallSession(
            id = "call_55",
            conversationId = "conv_1",
            callerUid = "u_caller",
            callerName = "Aarav",
            calleeUid = "u_callee",
            calleeName = "Srijana",
            memberUids = listOf("u_caller", "u_callee"),
            status = "RINGING",
            callerApproved = true,
            calleeApproved = false,
            autoApproveEnabled = true,
            autoApproveDelaySec = 30,
            autoApproveAtMs = System.currentTimeMillis() + 30_000L
        )

        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)

        composeTestRule.setContent {
            MeroMayaluTheme {
                MutualConsentCallOverlay(
                    callSession = ringingCall,
                    currentUid = "u_callee",
                    language = AppLanguage.ENGLISH,
                    hapticEnabled = false,
                    onApproveSide = { id, isCaller ->
                        approvedCallId = id
                        approvedIsCaller = isCaller
                    },
                    onDeclineOrEndCall = { _, _ -> },
                    onTransmitAudioChunk = { _, _, _ -> },
                    onShowError = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("mutual_consent_call_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("call_caller_status_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("call_callee_status_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("call_auto_approve_countdown_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("call_approve_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals("call_55", approvedCallId)
        assertFalse(approvedIsCaller ?: true)
    }

    @Test
    fun `settingsScreen exposes custom reminders, auto accept toggle, and custom call auto approve timer`() {
        var openedReminders = false
        var autoAcceptValue: Boolean? = null
        var callAutoEnabled: Boolean? = null
        var callAutoDelaySec: Int? = null

        composeTestRule.setContent {
            MeroMayaluTheme {
                SettingsScreen(
                    language = AppLanguage.ENGLISH,
                    localPrefs = LocalAppPreferences(
                        language = AppLanguage.ENGLISH,
                        callAutoApproveEnabled = true,
                        callAutoApproveDelaySec = 5
                    ),
                    privateUser = null,
                    blockedUsers = emptyList(),
                    buildExportData = { error("Not invoked in this test") },
                    onBack = {},
                    onSelectLanguage = {},
                    onSelectThemeCatalog = {},
                    onSelectFontCatalog = {},
                    onSelectThemeMode = {},
                    onToggleAppLock = {},
                    onToggleBoolean = { _, _ -> },
                    onToggleVisibility = {},
                    onUnblockUser = {},
                    onExportSuccessToast = {},
                    onSignOut = {},
                    onDeleteAccount = {},
                    onOpenCustomReminders = { openedReminders = true },
                    onToggleAutoAcceptInterests = { autoAcceptValue = it },
                    onUpdateCallAutoApprove = { enabled, delay ->
                        if (enabled != null) callAutoEnabled = enabled
                        if (delay != null) callAutoDelaySec = delay
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_custom_reminders_row").performScrollTo().performClick()
        assertTrue(openedReminders)

        composeTestRule.onNodeWithTag("settings_auto_accept_interests_switch").performScrollTo().performClick()
        assertEquals(true, autoAcceptValue)

        composeTestRule.onNodeWithTag("settings_call_auto_approve_seconds_input")
            .performScrollTo()
            .performTextReplacement("45")
        composeTestRule.onNodeWithTag("settings_call_auto_approve_apply").performScrollTo().performClick()
        assertEquals(45, callAutoDelaySec)

        composeTestRule.onNodeWithTag("settings_call_auto_approve_switch").performScrollTo().performClick()
        assertEquals(false, callAutoEnabled)
    }

    @Test
    fun `discoveryScreen omits distracting fixed match banner`() {
        composeTestRule.setContent {
            MeroMayaluTheme {
                DiscoveryScreen(
                    language = AppLanguage.ENGLISH,
                    subTab = DiscoverySubTab.FOR_YOU,
                    feedState = UiState.Success(
                        listOf(
                            PublicProfile(
                                uid = "u_srijana",
                                displayName = "Srijana",
                                age = 24,
                                gender = "Female",
                                publicLocationLabel = "Kathmandu, Nepal"
                            )
                        )
                    ),
                    hasPendingOutgoing = false,
                    incomingCount = 0,
                    onSelectSubTab = {},
                    onOpenNotifications = {},
                    onViewProfile = {},
                    onNotInterested = {},
                    onInterested = {},
                    onReportUser = {},
                    onBlockUser = {},
                    onRetry = {},
                    bottomPadding = 0.dp,
                    hasFixedMatch = true,
                    fixedMatchPartnerName = "Srijana"
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("discovery_fixed_match_banner").assertDoesNotExist()
        composeTestRule.onNodeWithTag("discovery_open_active_chat_button").assertDoesNotExist()
    }

    @Test
    fun `settingsScreen hosts fixed match toggle and active banner`() {
        var fixedMatchToggled: Boolean? = null
        var openedActiveChat = false

        composeTestRule.setContent {
            MeroMayaluTheme {
                SettingsScreen(
                    language = AppLanguage.ENGLISH,
                    localPrefs = LocalAppPreferences(
                        language = AppLanguage.ENGLISH,
                        fixedMatchEnabled = true
                    ),
                    privateUser = null,
                    blockedUsers = emptyList(),
                    buildExportData = { error("Not invoked in this test") },
                    onBack = {},
                    onSelectLanguage = {},
                    onSelectThemeCatalog = {},
                    onSelectFontCatalog = {},
                    onSelectThemeMode = {},
                    onToggleAppLock = {},
                    onToggleBoolean = { _, _ -> },
                    onToggleVisibility = {},
                    onUnblockUser = {},
                    onExportSuccessToast = {},
                    onSignOut = {},
                    onDeleteAccount = {},
                    hasFixedMatch = true,
                    fixedMatchPartnerName = "Srijana",
                    onToggleFixedMatch = { fixedMatchToggled = it },
                    onOpenActiveMatchChat = { openedActiveChat = true }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_fixed_match_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Fixed Match active with Srijana. Sending or accepting new interests is locked while you are talking.")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_open_active_chat_button").performScrollTo().performClick()
        assertTrue(openedActiveChat)

        composeTestRule.onNodeWithTag("settings_fixed_match_switch").performScrollTo().performClick()
        assertEquals(false, fixedMatchToggled)
    }

    @Test
    fun `settingsScreen renders Appearance section with all 3 global UI themes and switches style`() {
        var chosenStyle: MeroUiStyle? = null

        composeTestRule.setContent {
            MeroMayaluTheme(uiStyle = MeroUiStyle.CREAMY_AESTHETIC) {
                SettingsScreen(
                    language = AppLanguage.ENGLISH,
                    localPrefs = LocalAppPreferences(
                        language = AppLanguage.ENGLISH,
                        uiStyle = MeroUiStyle.CREAMY_AESTHETIC
                    ),
                    privateUser = null,
                    blockedUsers = emptyList(),
                    buildExportData = { error("Not invoked in this test") },
                    onBack = {},
                    onSelectLanguage = {},
                    onSelectThemeCatalog = {},
                    onSelectFontCatalog = {},
                    onSelectThemeMode = {},
                    onToggleAppLock = {},
                    onToggleBoolean = { _, _ -> },
                    onToggleVisibility = {},
                    onUnblockUser = {},
                    onExportSuccessToast = {},
                    onSignOut = {},
                    onDeleteAccount = {},
                    onSelectUiStyle = { chosenStyle = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_appearance_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_ui_style_neumorphism").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(MeroUiStyle.NEUMORPHISM, chosenStyle)

        composeTestRule.onNodeWithTag("settings_ui_style_glassmorphism").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(MeroUiStyle.GLASSMORPHISM, chosenStyle)

        composeTestRule.onNodeWithTag("settings_ui_style_creamy_aesthetic").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(MeroUiStyle.CREAMY_AESTHETIC, chosenStyle)
    }

    @Test
    fun `chatScreen renders chunked VIDEO message and supports playback button when storage URL uses firestore chunks`() {
        val conv = Conversation(
            id = "conv_v8",
            memberUids = listOf("u_me", "u_partner"),
            userAId = "u_me",
            userAName = "Aarav",
            userBId = "u_partner",
            userBName = "Srijana",
            status = "ACTIVE"
        )
        val chunkedVideoMsg = ChatMessage(
            id = "vid_chunk_99",
            senderUid = "u_partner",
            memberUids = listOf("u_me", "u_partner"),
            type = "VIDEO",
            mediaUrl = "firestore-chunks://conv_v8/vid_chunk_99",
            mediaChunkCount = 3,
            mediaWidth = 1080,
            mediaHeight = 1920,
            mediaDurationMs = 75_000L,
            audioDurationSec = 75,
            createdAt = Timestamp(System.currentTimeMillis() / 1000L, 0)
        )

        composeTestRule.setContent {
            MeroMayaluTheme(uiStyle = MeroUiStyle.GLASSMORPHISM) {
                ChatScreen(
                    currentUid = "u_me",
                    language = AppLanguage.ENGLISH,
                    conversationFlow = flowOf(conv),
                    messagesFlow = flowOf(listOf(chunkedVideoMsg)),
                    rawMessagesFlow = flowOf(listOf(chunkedVideoMsg)),
                    onBack = {},
                    onViewPartnerProfile = {},
                    onSendText = { _, _ -> },
                    onSendVoice = { _, _ -> },
                    onDeleteMessage = { _, _ -> },
                    onToggleMute = {},
                    onBlockPartner = {},
                    onReportPartner = {},
                    onShowError = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_messages_list").performScrollToNode(hasTestTag("chat_bubble_vid_chunk_99"))
        composeTestRule.onNodeWithTag("chat_play_video_vid_chunk_99").assertExists()
        composeTestRule.onNodeWithText("1:15").assertExists()
        composeTestRule.onNodeWithTag("media_download_btn_vid_chunk_99").assertExists()
    }

    @Test
    fun `chatScreen renders document picker chip and DOCUMENT bubble with open and save actions`() {
        val conv = Conversation(
            id = "conv_doc_1",
            memberUids = listOf("u_me", "u_partner"),
            userAId = "u_me",
            userAName = "Aarav",
            userBId = "u_partner",
            userBName = "Srijana",
            status = "ACTIVE"
        )
        val docMsg = ChatMessage(
            id = "doc_pdf_1",
            senderUid = "u_partner",
            memberUids = listOf("u_me", "u_partner"),
            type = "DOCUMENT",
            mediaUrl = "firestore-chunks://conv_doc_1/doc_pdf_1",
            mediaChunkCount = 2,
            mediaMimeType = "application/pdf",
            mediaFileName = "Pokhara_Trip_Plan.pdf",
            mediaSizeBytes = 1_572_864L,
            createdAt = Timestamp(System.currentTimeMillis() / 1000L, 0)
        )

        composeTestRule.setContent {
            MeroMayaluTheme(uiStyle = MeroUiStyle.NEUMORPHISM) {
                ChatScreen(
                    currentUid = "u_me",
                    language = AppLanguage.ENGLISH,
                    conversationFlow = flowOf(conv),
                    messagesFlow = flowOf(listOf(docMsg)),
                    rawMessagesFlow = flowOf(listOf(docMsg)),
                    onBack = {},
                    onViewPartnerProfile = {},
                    onSendText = { _, _ -> },
                    onSendVoice = { _, _ -> },
                    onDeleteMessage = { _, _ -> },
                    onToggleMute = {},
                    onBlockPartner = {},
                    onReportPartner = {},
                    onShowError = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_pick_document_chip").assertExists()
        composeTestRule.onNodeWithTag("chat_messages_list").performScrollToNode(hasTestTag("chat_bubble_doc_pdf_1"))
        composeTestRule.onNodeWithTag("chat_doc_card_doc_pdf_1").assertExists()
        composeTestRule.onNodeWithTag("chat_open_doc_doc_pdf_1").assertExists()
        composeTestRule.onNodeWithTag("media_download_btn_doc_pdf_1").assertExists()
        composeTestRule.onNodeWithText("Pokhara_Trip_Plan.pdf").assertExists()
        composeTestRule.onNodeWithText("PDF").assertExists()
        composeTestRule.onNodeWithText("1.5 MB · PDF").assertExists()
    }

    @Test
    fun `settingsScreen exposes custom homepage wallpaper controls and auto high refresh rate switch`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val tempWallpaper = File(app.filesDir, "test_wallpaper_portrait.jpg")
        val bmp = Bitmap.createBitmap(120, 240, Bitmap.Config.ARGB_8888)
        tempWallpaper.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }

        var removedWallpaper = false
        var toggledHighRefresh: Boolean? = null

        composeTestRule.setContent {
            MeroMayaluTheme {
                SettingsScreen(
                    language = AppLanguage.ENGLISH,
                    localPrefs = LocalAppPreferences(
                        language = AppLanguage.ENGLISH,
                        homepageWallpaperPath = tempWallpaper.absolutePath,
                        autoHighRefreshRate = true
                    ),
                    privateUser = null,
                    blockedUsers = emptyList(),
                    buildExportData = { error("Not invoked in this test") },
                    onBack = {},
                    onSelectLanguage = {},
                    onSelectThemeCatalog = {},
                    onSelectFontCatalog = {},
                    onSelectThemeMode = {},
                    onToggleAppLock = {},
                    onToggleBoolean = { _, _ -> },
                    onToggleVisibility = {},
                    onUnblockUser = {},
                    onExportSuccessToast = {},
                    onSignOut = {},
                    onDeleteAccount = {},
                    onRemoveHomepageWallpaper = { removedWallpaper = true },
                    refreshRateInfo = DisplayRefreshInfo(
                        activeHz = 120f,
                        maxSupportedHz = 120f,
                        supportedRatesHz = listOf(120, 90, 60),
                        isPowerSaveMode = false,
                        highRefreshApplied = true
                    ),
                    onToggleAutoHighRefreshRate = { toggledHighRefresh = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_wallpaper_preview").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_wallpaper_import_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_wallpaper_remove_button").performScrollTo().performClick()
        assertTrue(removedWallpaper)

        composeTestRule.onNodeWithTag("settings_high_refresh_switch").performScrollTo().performClick()
        assertEquals(false, toggledHighRefresh)

        tempWallpaper.delete()
    }

    @Test
    fun `chatScreen renders transparent sticker bubble, sticker chip, and scheduled media edit dialog`() {
        val conv = Conversation(
            id = "conv_s91",
            memberUids = listOf("u_me", "u_partner"),
            userAId = "u_me",
            userAName = "Aarav",
            userBId = "u_partner",
            userBName = "Srijana",
            status = "ACTIVE"
        )
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val pngBytes = ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        val pngDataUri = "data:image/png;base64," + Base64.encodeToString(pngBytes, Base64.NO_WRAP)

        val stickerMsg = ChatMessage(
            id = "stk_1",
            senderUid = "u_partner",
            memberUids = listOf("u_me", "u_partner"),
            type = "STICKER",
            mediaData = pngDataUri,
            mediaMimeType = "image/png",
            mediaWidth = 64,
            mediaHeight = 64,
            createdAt = Timestamp(System.currentTimeMillis() / 1000L, 0)
        )
        val scheduledVideo = ScheduledMessage(
            id = "sched_vid_1",
            conversationId = "conv_s91",
            partnerUid = "u_partner",
            partnerName = "Srijana",
            type = "VIDEO",
            text = "Sunrise clip",
            mediaFileName = "sunrise.mp4",
            scheduledForMs = System.currentTimeMillis() + 900_000L,
            delayLabel = "15 min",
            status = "PENDING"
        )

        var updatedCaption = ""
        var updatedId = ""

        composeTestRule.setContent {
            MeroMayaluTheme {
                ChatScreen(
                    currentUid = "u_me",
                    language = AppLanguage.ENGLISH,
                    conversationFlow = flowOf(conv),
                    messagesFlow = flowOf(listOf(stickerMsg)),
                    rawMessagesFlow = flowOf(listOf(stickerMsg)),
                    onBack = {},
                    onViewPartnerProfile = {},
                    onSendText = { _, _ -> },
                    onSendVoice = { _, _ -> },
                    onDeleteMessage = { _, _ -> },
                    onToggleMute = {},
                    onBlockPartner = {},
                    onReportPartner = {},
                    onShowError = {},
                    scheduledMessages = listOf(scheduledVideo),
                    onUpdateScheduledMessage = { existing, newText, _, _, onDone ->
                        updatedId = existing.id
                        updatedCaption = newText
                        onDone()
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("chat_sticker_button").assertExists()
        composeTestRule.onNodeWithTag("chat_messages_list").performScrollToNode(hasTestTag("chat_bubble_stk_1"))
        composeTestRule.onNodeWithTag("chat_sticker_stk_1", useUnmergedTree = true).assertExists()

        // Reschedule / edit existing scheduled media message
        composeTestRule.onNodeWithTag("edit_scheduled_msg_sched_vid_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("schedule_message_text_input").performScrollTo().performTextReplacement("Evening clip")
        composeTestRule.onNodeWithTag("confirm_schedule_message_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals("sched_vid_1", updatedId)
        assertEquals("Evening clip", updatedCaption)

        // Open new schedule dialog and verify Photo, Video, and Voice attachment options + Date/Time mode
        composeTestRule.onNodeWithTag("chat_schedule_message_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("schedule_attach_photo_chip").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("schedule_attach_video_chip").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("schedule_attach_voice_chip").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("schedule_mode_datetime").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("schedule_pick_datetime_button").performScrollTo().assertIsDisplayed()
    }
}
