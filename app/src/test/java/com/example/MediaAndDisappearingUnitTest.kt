package com.example

import com.example.core.domain.ChatMessage
import com.example.core.media.CustomDurationUnit
import com.example.core.media.DisappearingMediaEvaluator
import com.example.core.media.DisappearingMediaPresets
import com.example.core.media.MediaStoreDownloadHelper
import com.example.core.media.TrustedClock
import com.example.core.util.MediaFormatters
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaAndDisappearingUnitTest {

    @Test
    fun disappearingPresets_includeAllElevenStandardDurations() {
        val expectedSeconds = listOf(
            0L,
            5L * 60L,
            10L * 60L,
            15L * 60L,
            30L * 60L,
            3600L,
            5L * 3600L,
            12L * 3600L,
            24L * 3600L,
            2L * 86400L,
            7L * 86400L
        )
        assertEquals(expectedSeconds.size, DisappearingMediaPresets.ALL.size)
        assertEquals(expectedSeconds, DisappearingMediaPresets.ALL.map { it.durationSec })
        expectedSeconds.forEach { sec ->
            assertTrue("Expected preset $sec", DisappearingMediaPresets.isStandardPreset(sec))
        }
        assertFalse(DisappearingMediaPresets.isStandardPreset(45L * 60L))
    }

    @Test
    fun customDurationToSeconds_convertsAndClampsProperly() {
        assertEquals(0L, DisappearingMediaPresets.customDurationToSeconds(0, CustomDurationUnit.MINUTES))
        assertEquals(0L, DisappearingMediaPresets.customDurationToSeconds(-5, CustomDurationUnit.HOURS))
        assertEquals(45L * 60L, DisappearingMediaPresets.customDurationToSeconds(45, CustomDurationUnit.MINUTES))
        assertEquals(3L * 3600L, DisappearingMediaPresets.customDurationToSeconds(3, CustomDurationUnit.HOURS))
        assertEquals(14L * 86400L, DisappearingMediaPresets.customDurationToSeconds(14, CustomDurationUnit.DAYS))
        assertEquals(
            DisappearingMediaPresets.MAX_CUSTOM_DURATION_SEC,
            DisappearingMediaPresets.customDurationToSeconds(999, CustomDurationUnit.DAYS)
        )
        assertEquals("45 minutes (Custom)", DisappearingMediaPresets.formatDurationLabel(45L * 60L, isNepali = false))
        assertEquals("3 days (Custom)", DisappearingMediaPresets.formatDurationLabel(3L * 86400L, isNepali = false))
    }

    @Test
    fun remainingCountdown_formatsDaysHoursMinutesSecondsAndExpired() {
        val now = 1_700_000_000_000L
        assertEquals("Expired", DisappearingMediaPresets.formatRemainingCountdown(now, now, isNepali = false))
        assertEquals("Expired", DisappearingMediaPresets.formatRemainingCountdown(now - 5_000L, now, isNepali = false))
        assertEquals("45s left", DisappearingMediaPresets.formatRemainingCountdown(now + 45_000L, now, isNepali = false))
        assertEquals("4m 30s left", DisappearingMediaPresets.formatRemainingCountdown(now + 270_000L, now, isNepali = false))
        assertEquals("2h 15m left", DisappearingMediaPresets.formatRemainingCountdown(now + (2 * 3600 + 15 * 60) * 1000L, now, isNepali = false))
        assertEquals("2d 3h left", DisappearingMediaPresets.formatRemainingCountdown(now + (51 * 3600) * 1000L, now, isNepali = false))
    }

    @Test
    fun trustedClock_advancesMonotonicallyUsingElapsedRealtime() {
        val serverT0 = 1_800_000_000_000L
        val elapsedT0 = 100_000L
        TrustedClock.recordServerTimestamp(serverMs = serverT0, elapsedRealtimeMs = elapsedT0)

        assertTrue(TrustedClock.hasTrustedAnchor())
        assertEquals(serverT0 + 60_000L, TrustedClock.currentTrustedTimeMs(elapsedT0 + 60_000L))
        // Negative delta (clock manipulation or stale read) never moves anchor backward below anchor
        assertEquals(serverT0, TrustedClock.currentTrustedTimeMs(elapsedT0 - 5_000L))
    }

    @Test
    fun disappearingEvaluator_handlesServerExpiresAtFallbackDurationAndTombstones() {
        val createdSec = 1_750_000_000L
        val createdTs = Timestamp(createdSec, 0)
        val expiresTs = Timestamp(createdSec + 300L, 0)

        val msgWithExpires = ChatMessage(
            id = "m1",
            type = "IMAGE",
            disappearingDurationSec = 300L,
            expiresAt = expiresTs,
            createdAt = createdTs
        )
        assertEquals((createdSec + 300L) * 1000L, DisappearingMediaEvaluator.computeExpiresAtMs(msgWithExpires))
        assertFalse(DisappearingMediaEvaluator.isExpired(msgWithExpires, (createdSec + 299L) * 1000L, emptySet()))
        assertTrue(DisappearingMediaEvaluator.isExpired(msgWithExpires, (createdSec + 300L) * 1000L, emptySet()))

        // Offline tombstone prevents reappearance even before computed time
        assertTrue(DisappearingMediaEvaluator.isExpired(msgWithExpires, (createdSec + 10L) * 1000L, setOf("m1")))

        // Server expired flag also triggers immediate exclusion
        assertTrue(DisappearingMediaEvaluator.isExpired(msgWithExpires.copy(expired = true), createdSec * 1000L, emptySet()))

        // Message with disappearingDurationSec & createdAt only (no explicit expiresAt yet)
        val derivedMsg = ChatMessage(
            id = "m2",
            type = "VIDEO",
            disappearingDurationSec = 600L,
            createdAt = createdTs
        )
        assertEquals((createdSec + 600L) * 1000L, DisappearingMediaEvaluator.computeExpiresAtMs(derivedMsg))

        // Never-expiring media
        val permanentMsg = ChatMessage(id = "m3", type = "IMAGE", disappearingDurationSec = 0L, createdAt = createdTs)
        assertNull(DisappearingMediaEvaluator.computeExpiresAtMs(permanentMsg))
        assertFalse(DisappearingMediaEvaluator.isExpired(permanentMsg, Long.MAX_VALUE / 2, emptySet()))
    }

    @Test
    fun mediaFormatters_preserveAspectRatioFormatDurationsAndExtensions() {
        assertEquals("0:05", MediaFormatters.formatDuration(5_000L))
        assertEquals("2:15", MediaFormatters.formatDuration(135_000L))
        assertEquals("1:05:09", MediaFormatters.formatDuration(3909_000L))
        assertEquals("0:00", MediaFormatters.formatDuration(-500L))

        // Portrait, landscape, square, extremes, and invalid
        assertEquals(9f / 16f, MediaFormatters.computeDisplayAspectRatio(1080, 1920)!!, 0.001f)
        assertEquals(16f / 9f, MediaFormatters.computeDisplayAspectRatio(1920, 1080)!!, 0.001f)
        assertEquals(1f, MediaFormatters.computeDisplayAspectRatio(1024, 1024)!!, 0.001f)
        assertEquals(0.45f, MediaFormatters.computeDisplayAspectRatio(100, 1000)!!, 0.001f)
        assertEquals(2.4f, MediaFormatters.computeDisplayAspectRatio(4000, 500)!!, 0.001f)
        assertNull(MediaFormatters.computeDisplayAspectRatio(0, 1080))
        assertNull(MediaFormatters.computeDisplayAspectRatio(1080, 0))

        assertEquals("mov", MediaFormatters.extensionForMime("video/quicktime", "mp4"))
        assertEquals("m4a", MediaFormatters.extensionForMime("audio/mp4; codecs=mp4a.40.2", "aac"))
        assertEquals("webp", MediaFormatters.extensionForMime("image/webp", "jpg"))

        val videoFile = MediaStoreDownloadHelper.buildDownloadFileName(
            ChatMessage(
                id = "msg_987654",
                type = "VIDEO",
                mediaFileName = "Pokhara Lakeside.mov",
                mediaMimeType = "video/quicktime"
            )
        )
        assertNotNull(videoFile)
        assertTrue(videoFile.endsWith(".mov"))
        assertTrue(videoFile.contains("Pokhara_Lakeside"))
        assertEquals("Pictures/Mero Mayalu", MediaStoreDownloadHelper.targetFolderLabel("IMAGE"))
        assertEquals("Movies/Mero Mayalu", MediaStoreDownloadHelper.targetFolderLabel("VIDEO"))
        assertEquals("Music/Mero Mayalu", MediaStoreDownloadHelper.targetFolderLabel("VOICE"))
    }
}
