package com.example

import com.example.core.audio.MeroRingtoneCatalog
import com.example.core.designsystem.MeroFontCatalog
import com.example.core.designsystem.MeroMotionConfig
import com.example.core.designsystem.MeroThemeCatalog
import com.example.core.designsystem.MeroUiStyle
import com.example.core.designsystem.tokensFor
import com.example.core.domain.ChatMessage
import com.example.core.domain.SavedNote
import com.example.core.firebase.MapsGroundingService
import com.example.core.localization.AppStrings
import com.example.core.notifications.CustomScheduleManager
import com.example.core.util.BikramSambatConverter
import com.example.core.util.DataExportHelper
import com.example.core.util.DisplayRefreshInfo
import com.example.core.util.ExportUserData
import com.example.core.util.MediaHelper
import com.example.feature.chat.ChatLinkHelper
import com.example.feature.culture.NepaliCultureQuizBank
import com.example.feature.culture.QuizCategory
import com.example.core.data.LocalAppPreferences
import com.example.core.domain.ActiveMatchLock
import com.example.core.domain.CallSession
import com.example.core.domain.CustomEventReminder
import com.example.core.domain.InterestQuotaHelper
import com.example.core.domain.ScheduledMessage
import com.example.core.media.MediaStoreDownloadHelper
import com.example.core.update.GitHubUpdateManager
import com.example.core.util.MediaFormatters
import com.example.feature.main.MeroUserErrorSanitizer
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExampleUnitTest {
    @Test
    fun bikramSambatRoundTrip_isAccurate() {
        val bs2080NewYear = BikramSambatConverter.toLocalDate(2080, 1, 1)
        assertEquals(LocalDate.of(2023, 4, 14), bs2080NewYear)

        val parsed = BikramSambatConverter.parseBsToLocalDate("2057-02-01")
        assertNotNull(parsed)
        val roundTripBs = BikramSambatConverter.fromLocalDate(parsed!!)
        assertNotNull(roundTripBs)
        assertEquals("2057-02-01", roundTripBs!!.formatNumeric())
    }

    @Test
    fun upcomingFestivalCountdown_returnsSortedList() {
        val list = BikramSambatConverter.upcomingFestivalsWithCountdown(LocalDate.of(2026, 4, 15))
        assertTrue(list.isNotEmpty())
        assertTrue(list.zipWithNext().all { (a, b) -> a.daysRemaining <= b.daysRemaining })
    }

    @Test
    fun themeAndFontCatalogs_haveExpectedCounts() {
        assertEquals(20, MeroThemeCatalog.entries.size)
        assertEquals(22, MeroFontCatalog.entries.size)
        assertTrue(MeroFontCatalog.entries.any { it == MeroFontCatalog.SYSTEM })
        assertTrue(MeroFontCatalog.entries.any { it == MeroFontCatalog.KURALE })
        assertTrue(MeroThemeCatalog.entries.any { it == MeroThemeCatalog.ANNAPURNA_AURORA })
    }

    @Test
    fun dataExportHelper_formatsJsonCsvAndTxtAccurately() {
        val sample = ExportUserData(
            uid = "u_123",
            displayName = "Aarav Shrestha",
            gender = "Male",
            age = 24,
            dateOfBirthPrivate = "2002-03-11",
            province = "Bagmati",
            district = "Kathmandu",
            municipality = "Patan",
            culturalBadge = "Newar Heritage",
            bio = "Chiya, music, and mountain trails",
            lookingFor = "Meaningful bond",
            interests = listOf("Chiya", "Travel"),
            prompts = listOf("Favorite food::Samay Baji"),
            outgoingRequestsCount = 1,
            incomingRequestsCount = 2,
            activeConversationsCount = 1,
            savedNotes = listOf(
                SavedNote(
                    id = "n1",
                    title = "Patan Walk",
                    noteText = "Morning masala chiya near Durbar Square",
                    sourceAuthorName = "Srijana"
                )
            )
        )
        val json = DataExportHelper.toJson(sample)
        assertTrue(json.contains("\"displayName\": \"Aarav Shrestha\""))
        assertTrue(json.contains("\"title\": \"Patan Walk\""))

        val csv = DataExportHelper.toCsv(sample)
        assertTrue(csv.startsWith("Section,Field,Value"))
        assertTrue(csv.contains("\"Chiya, music, and mountain trails\""))

        val txt = DataExportHelper.toPlainText(sample)
        assertTrue(txt.contains("MERO MAYALU - PERSONAL DATA EXPORT"))
        assertTrue(txt.contains("Patan Walk"))
    }

    @Test
    fun nepaliCultureQuizBank_allQuestionsAreValidAndBilingual() {
        val qs = NepaliCultureQuizBank.questions
        assertTrue(qs.size >= 10)
        qs.forEach { q ->
            assertTrue(q.questionEn.isNotBlank() && q.questionNe.isNotBlank())
            assertEquals(4, q.optionsEn.size)
            assertEquals(4, q.optionsNe.size)
            assertTrue(q.correctIndex in 0..3)
            assertTrue(q.explanationEn.isNotBlank() && q.explanationNe.isNotBlank())
        }
        assertTrue(qs.any { it.category == QuizCategory.LANGUAGES })
        assertTrue(qs.any { it.category == QuizCategory.NORMS })
        assertTrue(qs.any { it.category == QuizCategory.VALUES })
    }

    @Test
    fun locationServiceHelper_privacyGridAndCompatibilityWorkCorrectly() {
        val roundedLat = com.example.core.util.LocationServiceHelper.roundToCoarsePrivacyGrid(27.717245)
        val roundedLng = com.example.core.util.LocationServiceHelper.roundToCoarsePrivacyGrid(85.323987)
        assertEquals(27.72, roundedLat, 0.001)
        assertEquals(85.32, roundedLng, 0.001)

        val me = com.example.core.domain.PublicProfile(
            uid = "u1",
            displayName = "Rohan",
            district = "Kathmandu",
            province = "Bagmati",
            interests = listOf("Chiya", "Music", "Travel"),
            favoriteActivities = listOf("chiya_walk", "momo_tasting"),
            currentVibeId = "chiya_guff",
            locationSharingEnabled = true,
            approxLat = 27.72,
            approxLng = 85.32
        )
        val other = com.example.core.domain.PublicProfile(
            uid = "u2",
            displayName = "Srijana",
            district = "Lalitpur",
            province = "Bagmati",
            interests = listOf("Chiya", "Culture", "Music"),
            favoriteActivities = listOf("chiya_walk"),
            currentVibeId = "chiya_guff",
            locationSharingEnabled = true,
            approxLat = 27.66,
            approxLng = 85.32
        )
        val distKm = com.example.core.util.LocationServiceHelper.estimateDistanceKm(me, other)
        assertNotNull(distKm)
        assertTrue(distKm!! in 1..15)

        val comp = com.example.core.util.LocationServiceHelper.computeCompatibility(me, other)
        assertTrue(comp.totalPercent in 75..98)
        assertTrue(comp.matchedTags.contains("Chiya"))
        assertTrue(com.example.core.util.LocationServiceHelper.NEPALI_VIBE_CARDS.isNotEmpty())
        assertTrue(com.example.core.util.LocationServiceHelper.NEPALI_ACTIVITY_OPTIONS.isNotEmpty())
        assertTrue(com.example.core.util.LocationServiceHelper.DAILY_QUESTIONS.isNotEmpty())
        assertTrue(com.example.core.util.LocationServiceHelper.NEPALI_CITIES.any { it.cityEn.equals("Itahari", ignoreCase = true) })

        val onlineUser = me.copy(onlineNow = true)
        val offlineUser = other.copy(onlineNow = false)
        assertTrue(com.example.core.util.LocationServiceHelper.isProfileOnline(onlineUser))
        assertTrue(!com.example.core.util.LocationServiceHelper.isProfileOnline(offlineUser))
        assertEquals("Online", com.example.core.util.LocationServiceHelper.formatPresenceLabel(onlineUser, isNepali = false))
        assertEquals("Offline", com.example.core.util.LocationServiceHelper.formatPresenceLabel(offlineUser, isNepali = false))
    }

    @Test
    fun v6MaxFeatures_ringtonesLinksQuickRepliesAndInstantHangoutWork() {
        assertEquals(6, MeroRingtoneCatalog.options.size)
        assertTrue(MeroRingtoneCatalog.options.any { it.id == MeroRingtoneCatalog.ID_DEVICE_DEFAULT })
        assertTrue(MeroRingtoneCatalog.options.any { it.id == MeroRingtoneCatalog.ID_CUSTOM })

        val sampleMsg = "Check https://meromayalu.np/plan or www.visitnepal.com and email hi@nepal.org or tel:+9779800000000"
        val links = ChatLinkHelper.extractLinks(sampleMsg)
        assertEquals(4, links.size)
        assertEquals("https://meromayalu.np/plan", links[0].normalizedUri)
        assertEquals("https://www.visitnepal.com", links[1].normalizedUri)
        assertEquals("https://nepal.org", links[2].normalizedUri) // verify domain extraction works cleanly
        assertTrue(links.any { it.normalizedUri == "tel:+9779800000000" })

        val maleSuggestionsEn = ChatLinkHelper.quickRepliesFor("Male", isNepali = false)
        val femaleSuggestionsNe = ChatLinkHelper.quickRepliesFor("Female", isNepali = true)
        assertTrue(maleSuggestionsEn.size >= 4)
        assertTrue(femaleSuggestionsNe.size >= 4)
        assertFalse(maleSuggestionsEn == ChatLinkHelper.quickRepliesFor("Female", isNepali = false))

        assertTrue(AppStrings.English.disclaimerBody.isNotBlank())
        assertTrue(AppStrings.Nepali.disclaimerBody.isNotBlank())

        val itinerary = MapsGroundingService().buildInstantHangoutItinerary(
            city = "Itahari",
            budgetNpr = 2000,
            groupSize = 2,
            durationLabel = "Half Day",
            preferredActivities = listOf("Chiya & Cafe", "Nature & Park"),
            isNepali = false,
            forceFreshVariation = false
        )
        assertTrue(itinerary.stops.isNotEmpty())
        assertTrue(itinerary.city.contains("Itahari", ignoreCase = true))
    }

    @Test
    fun v71Elite_interestQuotaAndGithubUpdaterWorkCorrectly() {
        val nowMs = 1_800_000_000_000L
        val sent2HoursAgo = Timestamp((nowMs - 2L * 3600L * 1000L) / 1000L, 0)
        val rem2h = InterestQuotaHelper.remainingDailyCooldownMs(
            lastInterestSentAt = sent2HoursAgo,
            fallbackLatestOutgoingAt = null,
            nowTrustedMs = nowMs
        )
        assertEquals(22L * 3600L * 1000L, rem2h)
        assertEquals("22h", InterestQuotaHelper.formatCooldownDuration(rem2h, isNepali = false))
        assertEquals("22 घण्टा", InterestQuotaHelper.formatCooldownDuration(rem2h, isNepali = true))

        val sent25HoursAgo = Timestamp((nowMs - 25L * 3600L * 1000L) / 1000L, 0)
        val rem25h = InterestQuotaHelper.remainingDailyCooldownMs(
            lastInterestSentAt = sent25HoursAgo,
            fallbackLatestOutgoingAt = null,
            nowTrustedMs = nowMs
        )
        assertEquals(0L, rem25h)

        // Multiple interests to the same profile denied by default even with 0 cooldown
        assertFalse(
            InterestQuotaHelper.canSendInterestToProfile(
                targetUid = "user_b",
                alreadyInterestedUids = setOf("user_b"),
                hasPendingOutgoing = false,
                remainingDailyCooldownMs = 0L
            )
        )
        // New target during 24h cooldown also denied
        assertFalse(
            InterestQuotaHelper.canSendInterestToProfile(
                targetUid = "user_c",
                alreadyInterestedUids = setOf("user_b"),
                hasPendingOutgoing = false,
                remainingDailyCooldownMs = rem2h
            )
        )
        // New target after 24h cooldown and no duplicate is allowed
        assertTrue(
            InterestQuotaHelper.canSendInterestToProfile(
                targetUid = "user_c",
                alreadyInterestedUids = setOf("user_b"),
                hasPendingOutgoing = false,
                remainingDailyCooldownMs = 0L
            )
        )

        assertEquals("v7.2 Elite", GitHubUpdateManager.extractDisplayVersionLabel("debug-apk-build-15-1", "Mero Mayalu v7.2 Elite"))
        assertEquals(Triple(7, 1, 0), GitHubUpdateManager.parseSemanticTuple("7.1 Elite"))
        assertTrue(
            GitHubUpdateManager.isRemoteReleaseNewer(
                currentVersionName = "7.1 Elite",
                currentVersionCode = 10,
                remoteTag = "debug-apk-build-15-1",
                remoteTitle = "Mero Mayalu v7.2 Elite"
            )
        )
        assertFalse(
            GitHubUpdateManager.isRemoteReleaseNewer(
                currentVersionName = "7.1 Elite",
                currentVersionCode = 10,
                remoteTag = "v7.1-elite",
                remoteTitle = "Mero Mayalu v7.1 Elite"
            )
        )
        assertFalse(
            GitHubUpdateManager.isRemoteReleaseNewer(
                currentVersionName = "7.1 Elite",
                currentVersionCode = 10,
                remoteTag = "v6.0",
                remoteTitle = "Mero Mayalu v6.0 MAX"
            )
        )
        assertTrue(
            GitHubUpdateManager.isRemoteReleaseNewer(
                currentVersionName = "7.1 Elite",
                currentVersionCode = 10,
                remoteTag = "debug-apk-build-12-1",
                remoteTitle = "Mero Mayalu APK Build 12"
            )
        )

        // Disclaimer strings reflect SummerShot 9.1 rules, Fixed Match & GitHub updates
        assertTrue(AppStrings.English.disclaimerTitle.contains("SummerShot 9.1"))
        assertTrue(AppStrings.English.disclaimerBody.contains("Fixed Match"))
        assertTrue(AppStrings.English.disclaimerBody.contains("GitHub"))
        assertTrue(AppStrings.Nepali.disclaimerTitle.contains("SummerShot 9.1"))
        assertTrue(AppStrings.Nepali.disclaimerBody.contains("फिक्स म्याच"))
        assertTrue(AppStrings.Nepali.disclaimerBody.contains("GitHub"))
    }

    @Test
    fun v75Extreme_modelsPreferencesAndStringsWorkCorrectly() {
        val prefs = LocalAppPreferences()
        assertFalse(prefs.autoAcceptInterests)
        assertTrue(prefs.fixedMatchEnabled)
        assertFalse(prefs.callAutoApproveEnabled)
        assertEquals(5, prefs.callAutoApproveDelaySec)

        val call = CallSession(
            id = "call_1",
            callerUid = "u1",
            calleeUid = "u2",
            callerApproved = true,
            calleeApproved = false,
            autoApproveEnabled = true,
            autoApproveDelaySec = 15,
            autoApproveAtMs = 1_800_000_015_000L
        )
        assertTrue(call.callerApproved)
        assertFalse(call.calleeApproved)
        assertEquals(15, call.autoApproveDelaySec)

        val lock = ActiveMatchLock(
            id = "current",
            partnerUid = "u2",
            partnerName = "Srijana",
            conversationId = "conv_1"
        )
        assertEquals("conv_1", lock.conversationId)

        val sched = ScheduledMessage(
            id = "sched_1",
            conversationId = "conv_1",
            text = "Subha Prabhat!",
            scheduledForMs = 1_800_000_060_000L,
            status = "PENDING"
        )
        assertEquals("PENDING", sched.status)

        val reminder = CustomEventReminder(
            id = "rem_1",
            title = "Patan Chiya Date",
            category = "Meetup",
            remindAtMs = 1_800_000_120_000L,
            triggered = false
        )
        assertFalse(reminder.triggered)

        // Bilingual v7.5,EXTREME UI strings
        assertTrue(AppStrings.English.fixedMatchTitle.isNotBlank())
        assertTrue(AppStrings.Nepali.fixedMatchTitle.isNotBlank())
        assertTrue(AppStrings.English.fixedMatchToggleLabel.isNotBlank())
        assertTrue(AppStrings.Nepali.fixedMatchToggleLabel.isNotBlank())
        assertTrue(AppStrings.English.fixedMatchToggleSubtitleOn.isNotBlank())
        assertTrue(AppStrings.English.fixedMatchToggleSubtitleOff.isNotBlank())
        assertTrue(AppStrings.Nepali.fixedMatchToggleSubtitleOn.isNotBlank())
        assertTrue(AppStrings.Nepali.fixedMatchToggleSubtitleOff.isNotBlank())
        assertTrue(AppStrings.English.unmatchActionLabel.isNotBlank())
        assertTrue(AppStrings.Nepali.unmatchActionLabel.isNotBlank())
        assertTrue(AppStrings.English.scheduleMessageTitle.isNotBlank())
        assertTrue(AppStrings.Nepali.scheduleMessageTitle.isNotBlank())
        assertTrue(AppStrings.English.customRemindersTitle.isNotBlank())
        assertTrue(AppStrings.Nepali.customRemindersTitle.isNotBlank())
        assertTrue(AppStrings.English.autoAcceptInterestsToggle.isNotBlank())
        assertTrue(AppStrings.Nepali.autoAcceptInterestsToggle.isNotBlank())
        assertTrue(AppStrings.English.callAutoApproveToggle.isNotBlank())
        assertTrue(AppStrings.Nepali.callAutoApproveToggle.isNotBlank())
    }

    @Test
    fun v80Mintice_uiStylesAndMediaChunkSupport() {
        assertEquals(3, MeroUiStyle.entries.size)
        assertEquals(MeroUiStyle.CREAMY_AESTHETIC, LocalAppPreferences().uiStyle)
        assertEquals(MeroUiStyle.NEUMORPHISM, MeroUiStyle.fromId("neumorphism"))
        assertEquals(MeroUiStyle.GLASSMORPHISM, MeroUiStyle.fromId("glassmorphism"))
        assertEquals(MeroUiStyle.CREAMY_AESTHETIC, MeroUiStyle.fromId("creamy_aesthetic"))
        assertEquals(MeroUiStyle.CREAMY_AESTHETIC, MeroUiStyle.fromId("unknown"))

        val neuLight = tokensFor(MeroThemeCatalog.HIMALAYAN_DUSK, dark = false, uiStyle = MeroUiStyle.NEUMORPHISM)
        val glassLight = tokensFor(MeroThemeCatalog.HIMALAYAN_DUSK, dark = false, uiStyle = MeroUiStyle.GLASSMORPHISM)
        val creamLight = tokensFor(MeroThemeCatalog.HIMALAYAN_DUSK, dark = false, uiStyle = MeroUiStyle.CREAMY_AESTHETIC)
        assertTrue(neuLight.bg != glassLight.bg)
        assertTrue(creamLight.bg != glassLight.bg)
        assertTrue(glassLight.surface.alpha < 0.85f)
        assertEquals(1.0f, neuLight.surface.alpha, 0.001f)
        assertEquals(1.0f, creamLight.surface.alpha, 0.001f)

        val videoMsg = ChatMessage(
            id = "vid_chunk_1",
            type = "VIDEO",
            mediaUrl = "firestore-chunks://conv_1/vid_chunk_1",
            mediaChunkCount = 4,
            mediaWidth = 1080,
            mediaHeight = 1920,
            mediaDurationMs = 95_000L
        )
        assertEquals(4, videoMsg.mediaChunkCount)
        assertTrue(videoMsg.mediaUrl.startsWith("firestore-chunks://"))
        assertTrue(AppStrings.English.appearanceSectionTitle.isNotBlank())
        assertTrue(AppStrings.Nepali.appearanceSectionTitle.isNotBlank())
    }

    @Test
    fun errorSanitizerAndDocumentHelpers_hideDatabaseErrorsAndFormatAllFileTypes() {
        val leakedStorageError =
            "Cloud Storage bucket returned 404 (not provisioned yet) and video exceeds 20 MB chunk limit (33 MB). Choose a clip under 20 MB or enable Firebase Storage in Firebase Console"
        val cleanVideoEn = MeroUserErrorSanitizer.sanitizeMediaError(
            raw = leakedStorageError,
            mediaType = "VIDEO",
            isNepali = false
        )
        assertEquals("Choose a video clip under 20 MB.", cleanVideoEn)
        assertFalse(MeroUserErrorSanitizer.containsInternalBackendDetails(cleanVideoEn))

        val cleanVideoNe = MeroUserErrorSanitizer.sanitizeMediaError(
            raw = leakedStorageError,
            mediaType = "VIDEO",
            isNepali = true
        )
        assertEquals("२० MB भन्दा सानो भिडियो क्लिप छान्नुहोस्।", cleanVideoNe)
        assertFalse(MeroUserErrorSanitizer.containsInternalBackendDetails(cleanVideoNe))

        val cleanGeneral = MeroUserErrorSanitizer.sanitizeGeneralError(
            raw = "PERMISSION_DENIED: Firestore missing or insufficient permissions on collection",
            isNepali = false
        )
        assertFalse(MeroUserErrorSanitizer.containsInternalBackendDetails(cleanGeneral))

        val cleanDocError = MeroUserErrorSanitizer.sanitizeMediaError(
            raw = "File exceeds 20 MB limit on Storage bucket",
            mediaType = "DOCUMENT",
            isNepali = false
        )
        assertEquals("Choose a file under 20 MB.", cleanDocError)

        // Document helpers cover arbitrary extensions & MIME types
        assertEquals("pdf", MediaFormatters.extensionForMime("application/pdf", "bin"))
        assertEquals(
            "docx",
            MediaFormatters.extensionForMime("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "bin")
        )
        assertEquals(
            "xlsx",
            MediaFormatters.extensionForMime("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "bin")
        )
        assertEquals("zip", MediaFormatters.extensionForMime("application/zip", "bin"))
        assertEquals("application/pdf", MediaFormatters.guessMimeFromExtension("pdf"))
        assertEquals("text/plain", MediaFormatters.guessMimeFromExtension("txt"))
        assertEquals("application/octet-stream", MediaFormatters.guessMimeFromExtension("customext"))
        assertEquals("1.5 MB", MediaFormatters.formatFileSize(1_572_864L))

        val downloadName = MediaStoreDownloadHelper.buildDownloadFileName(
            ChatMessage(
                id = "doc_msg_42",
                type = "DOCUMENT",
                mediaMimeType = "application/pdf",
                mediaFileName = "Pokhara Itinerary.pdf"
            )
        )
        assertEquals("Pokhara_Itinerary_doc_msg_42.pdf", downloadName)
    }

    @Test
    fun summmershot91_stickersMotionScheduledMediaAndPlacesCacheWorkCorrectly() {
        // 1. Sticker format validation (PNG, WEBP, GIF allowed; JPEG/invalid rejected)
        val pngMagic = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D
        )
        assertEquals("image/png", MediaHelper.detectStickerMagicFormat(pngMagic)?.first)

        val gifMagic = "GIF89a......".toByteArray(Charsets.US_ASCII)
        assertEquals("image/gif", MediaHelper.detectStickerMagicFormat(gifMagic)?.first)

        val webpMagic = byteArrayOf(
            'R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte(),
            0x10, 0x00, 0x00, 0x00,
            'W'.code.toByte(), 'E'.code.toByte(), 'B'.code.toByte(), 'P'.code.toByte()
        )
        assertEquals("image/webp", MediaHelper.detectStickerMagicFormat(webpMagic)?.first)

        val jpegMagic = byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01
        )
        assertEquals(null, MediaHelper.detectStickerMagicFormat(jpegMagic))

        // 2. DisplayRefreshInfo & refresh-rate-adaptive motion config
        val prefs = LocalAppPreferences()
        assertTrue(prefs.autoHighRefreshRate)
        assertEquals("", prefs.homepageWallpaperPath)

        val refresh120 = DisplayRefreshInfo(
            activeHz = 120f,
            maxSupportedHz = 120f,
            supportedRatesHz = listOf(120, 90, 60),
            isPowerSaveMode = false,
            highRefreshApplied = true
        )
        assertTrue(refresh120.supportsHighRefresh)
        assertEquals("60Hz / 90Hz / 120Hz", refresh120.supportedRatesSummary)

        val motion120 = MeroMotionConfig(refreshRateHz = 120f, reducedMotion = false)
        val motion60 = MeroMotionConfig(refreshRateHz = 60f, reducedMotion = false)
        val motionReduced = MeroMotionConfig(refreshRateHz = 120f, reducedMotion = true)
        assertTrue(motion120.isHighRefresh)
        assertFalse(motion60.isHighRefresh)
        assertTrue(motion120.shortDurationMs < motion60.shortDurationMs)
        assertEquals(0, motionReduced.shortDurationMs)

        // 3. Scheduled media previews & default fields
        val photoSched = ScheduledMessage(id = "s_img", type = "IMAGE", text = "Sunset from Swayambhu")
        val videoSched = ScheduledMessage(id = "s_vid", type = "VIDEO", text = "")
        val voiceSched = ScheduledMessage(id = "s_aud", type = "VOICE", text = "")
        assertEquals("📷 Sunset from Swayambhu", CustomScheduleManager.formatScheduledPreview(photoSched))
        assertEquals("🎬 Video", CustomScheduleManager.formatScheduledPreview(videoSched))
        assertEquals("🎤 Voice Note", CustomScheduleManager.formatScheduledPreview(voiceSched))

        // 4. Heritage & Meetup Spot Finder instant bilingual discovery
        val mapsService = MapsGroundingService()
        val firstRes = mapsService.buildInstantPlacesResult("Pokhara lakeside", cityHint = "Pokhara", isNepali = false)
        assertTrue(firstRes.places.isNotEmpty())
        assertTrue(firstRes.places.any { it.title.isNotBlank() && it.uri.startsWith("https://") })
        val neRes = mapsService.buildInstantPlacesResult("मन्दिर र चिया", cityHint = "Kathmandu", isNepali = true)
        assertTrue(neRes.places.isNotEmpty())
        assertEquals(null, mapsService.getCachedPlacesResult("Pokhara lakeside", cityHint = "Pokhara", isNepali = false))
    }
}
