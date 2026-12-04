package com.example.core.media

import android.content.Context
import android.os.SystemClock
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.core.domain.ChatMessage
import com.example.core.notifications.MeroNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

data class DisappearingPresetOption(
    val id: String,
    val durationSec: Long,
    val labelEn: String,
    val labelNe: String
)

enum class CustomDurationUnit(
    val secondsPerUnit: Long,
    val labelEn: String,
    val labelNe: String
) {
    MINUTES(60L, "Minutes", "मिनेट"),
    HOURS(3600L, "Hours", "घण्टा"),
    DAYS(86400L, "Days", "दिन")
}

object DisappearingMediaPresets {
    val ALL: List<DisappearingPresetOption> = listOf(
        DisappearingPresetOption("never", 0L, "Never", "कहिल्यै नहट्ने"),
        DisappearingPresetOption("5m", 5L * 60L, "5 minutes", "५ मिनेट"),
        DisappearingPresetOption("10m", 10L * 60L, "10 minutes", "१० मिनेट"),
        DisappearingPresetOption("15m", 15L * 60L, "15 minutes", "१५ मिनेट"),
        DisappearingPresetOption("30m", 30L * 60L, "30 minutes", "३० मिनेट"),
        DisappearingPresetOption("1h", 60L * 60L, "1 hour", "१ घण्टा"),
        DisappearingPresetOption("5h", 5L * 3600L, "5 hours", "५ घण्टा"),
        DisappearingPresetOption("12h", 12L * 3600L, "12 hours", "१२ घण्टा"),
        DisappearingPresetOption("24h", 24L * 3600L, "24 hours (1 day)", "२४ घण्टा (१ दिन)"),
        DisappearingPresetOption("2d", 2L * 86400L, "2 days", "२ दिन"),
        DisappearingPresetOption("7d", 7L * 86400L, "7 days", "७ दिन")
    )

    const val MAX_CUSTOM_DURATION_SEC = 365L * 86400L

    fun customDurationToSeconds(amount: Int, unit: CustomDurationUnit): Long {
        if (amount <= 0) return 0L
        return (amount.toLong() * unit.secondsPerUnit).coerceIn(60L, MAX_CUSTOM_DURATION_SEC)
    }

    fun isStandardPreset(durationSec: Long): Boolean = ALL.any { it.durationSec == durationSec }

    fun formatDurationLabel(durationSec: Long, isNepali: Boolean): String {
        ALL.firstOrNull { it.durationSec == durationSec }?.let { preset ->
            return if (isNepali) preset.labelNe else preset.labelEn
        }
        return when {
            durationSec <= 0L -> if (isNepali) "कहिल्यै नहट्ने" else "Never"
            durationSec % 86400L == 0L -> {
                val days = durationSec / 86400L
                if (isNepali) "$days दिन (कस्टम)" else "$days ${if (days == 1L) "day" else "days"} (Custom)"
            }
            durationSec % 3600L == 0L -> {
                val hours = durationSec / 3600L
                if (isNepali) "$hours घण्टा (कस्टम)" else "$hours ${if (hours == 1L) "hour" else "hours"} (Custom)"
            }
            else -> {
                val mins = (durationSec / 60L).coerceAtLeast(1L)
                if (isNepali) "$mins मिनेट (कस्टम)" else "$mins ${if (mins == 1L) "minute" else "minutes"} (Custom)"
            }
        }
    }

    fun formatRemainingCountdown(expiresAtMs: Long, trustedNowMs: Long, isNepali: Boolean): String {
        val remSec = ((expiresAtMs - trustedNowMs) / 1000L).coerceAtLeast(0L)
        if (remSec <= 0L) return if (isNepali) "समाप्त भयो" else "Expired"
        val days = remSec / 86400L
        val hours = (remSec % 86400L) / 3600L
        val mins = (remSec % 3600L) / 60L
        val secs = remSec % 60L
        return when {
            days > 0L -> if (isNepali) "${days}द ${hours}घ बांकी" else "${days}d ${hours}h left"
            hours > 0L -> if (isNepali) "${hours}घ ${mins}मि बांकी" else "${hours}h ${mins}m left"
            mins > 0L -> if (isNepali) "${mins}मि ${secs}से बांकी" else "${mins}m ${secs}s left"
            else -> if (isNepali) "${secs}से बांकी" else "${secs}s left"
        }
    }
}

/**
 * Trusted server-time anchor combining confirmed Firestore server timestamps with monotonic
 * SystemClock.elapsedRealtime() so user edits to device wall clock cannot bypass disappearing
 * media expiration offline or online.
 */
object TrustedClock {
    @Volatile
    private var syncedElapsedAtAnchor: Long = 0L

    @Volatile
    private var syncedServerMsAtAnchor: Long = 0L

    @Volatile
    private var hasServerAnchor: Boolean = false

    fun recordServerTimestamp(serverMs: Long, elapsedRealtimeMs: Long = SystemClock.elapsedRealtime()) {
        if (serverMs <= 0L) return
        // Only advance anchor forward monotonically if reboot hasn't reset elapsedRealtime
        if (!hasServerAnchor || elapsedRealtimeMs < syncedElapsedAtAnchor ||
            (serverMs - currentTrustedTimeMs(elapsedRealtimeMs)) > -120_000L
        ) {
            syncedServerMsAtAnchor = serverMs
            syncedElapsedAtAnchor = elapsedRealtimeMs
            hasServerAnchor = true
        }
    }

    fun restorePersistedAnchor(lastKnownServerMs: Long, savedElapsedMs: Long, currentElapsedMs: Long = SystemClock.elapsedRealtime()) {
        if (lastKnownServerMs <= 0L) return
        if (!hasServerAnchor) {
            if (savedElapsedMs > 0L && currentElapsedMs >= savedElapsedMs) {
                syncedServerMsAtAnchor = lastKnownServerMs
                syncedElapsedAtAnchor = savedElapsedMs
            } else {
                // Device rebooted since last anchor; use monotonically >= lastKnownServerMs fallback
                syncedServerMsAtAnchor = maxOf(lastKnownServerMs, System.currentTimeMillis())
                syncedElapsedAtAnchor = currentElapsedMs
            }
            hasServerAnchor = true
        }
    }

    fun currentTrustedTimeMs(currentElapsedMs: Long = SystemClock.elapsedRealtime()): Long {
        if (!hasServerAnchor) return System.currentTimeMillis()
        val delta = (currentElapsedMs - syncedElapsedAtAnchor).coerceAtLeast(0L)
        return syncedServerMsAtAnchor + delta
    }

    fun hasTrustedAnchor(): Boolean = hasServerAnchor
}

object DisappearingMediaEvaluator {
    fun computeExpiresAtMs(message: ChatMessage): Long? {
        message.expiresAt?.let { ts ->
            val ms = ts.seconds * 1000L + ts.nanoseconds / 1_000_000L
            if (ms > 0L) return ms
        }
        val dur = message.disappearingDurationSec
        val created = message.createdAt
        if (dur > 0L && created != null) {
            return (created.seconds * 1000L + created.nanoseconds / 1_000_000L) + dur * 1000L
        }
        return null
    }

    fun isExpired(
        message: ChatMessage,
        trustedNowMs: Long,
        tombstoneIds: Set<String>
    ): Boolean {
        if (message.expired) return true
        if (message.id.isNotBlank() && message.id in tombstoneIds) return true
        val expMs = computeExpiresAtMs(message) ?: return false
        return trustedNowMs >= expMs
    }
}

class DisappearingMediaWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uid = Firebase.auth.currentUser?.uid ?: return Result.success()
        val db = Firebase.firestore("ai-studio-android-meromaya-8007eefe-5c12-4d68-9ad9-2f9a4054ec4d")
        return runCatching {
            val conversations = db.collection("conversations")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()

            val trustedNowMs = TrustedClock.currentTrustedTimeMs()
            var removedCount = 0

            for (convDoc in conversations.documents) {
                val msgSnaps = convDoc.reference.collection("messages")
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()

                val messages = msgSnaps.toObjects(ChatMessage::class.java)
                val expired = messages.filter { msg ->
                    val expMs = DisappearingMediaEvaluator.computeExpiresAtMs(msg)
                    msg.expired || (expMs != null && trustedNowMs >= expMs)
                }

                for (msg in expired) {
                    MeroStorageMediaManager.deleteLocalCachedFilesForMessage(applicationContext, msg.id)
                    MeroStorageMediaManager.deleteMessageAssets(msg.mediaStoragePath, msg.thumbnailStoragePath)
                    MeroStorageMediaManager.deleteMessageChunks(convDoc.id, msg.id, applicationContext)
                    runCatching {
                        convDoc.reference.collection("messages").document(msg.id).delete().await()
                    }
                    removedCount++
                }

                if (expired.isNotEmpty()) {
                    val newest = messages.filterNot { it in expired }
                        .maxByOrNull { it.createdAt ?: Timestamp(0, 0) }
                    val nextPreview = when (newest?.type) {
                        "IMAGE" -> "📷 Photo"
                        "VIDEO" -> "🎬 Video (${newest.audioDurationSec}s)"
                        "VOICE" -> "🎤 Voice note (${newest.audioDurationSec}s)"
                        "TEXT" -> newest.text.trim().take(200)
                        else -> ""
                    }
                    runCatching {
                        convDoc.reference.update(
                            mapOf(
                                "lastMessageText" to nextPreview,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }

            if (removedCount > 0) {
                MeroNotificationHelper.showDisappearingMediaExpiredNotification(
                    context = applicationContext,
                    expiredCount = removedCount,
                    isNepali = false
                )
            }
            Result.success()
        }.getOrElse { Result.retry() }
    }

    companion object {
        private const val WORK_NAME = "mero_disappearing_media_cleanup"

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<DisappearingMediaWorker>(15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
