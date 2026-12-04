package com.example.core.domain

import com.google.firebase.Timestamp

/**
 * Enforces Mero Mayalu's v7.1 Elite intentional connection rules:
 * 1. Maximum 1 new outgoing interest request per 24 hours (1 day).
 * 2. Multiple/duplicate interests to the same profile are denied by default.
 */
object InterestQuotaHelper {

    const val ONE_DAY_MS: Long = 24L * 60L * 60L * 1000L

    fun remainingDailyCooldownMs(
        lastInterestSentAt: Timestamp?,
        fallbackLatestOutgoingAt: Timestamp?,
        nowTrustedMs: Long
    ): Long {
        val anchor = lastInterestSentAt ?: fallbackLatestOutgoingAt ?: return 0L
        val sentMs = anchor.seconds * 1000L + anchor.nanoseconds / 1_000_000L
        if (sentMs <= 0L) return 0L
        val unlockMs = sentMs + ONE_DAY_MS
        return (unlockMs - nowTrustedMs).coerceAtLeast(0L)
    }

    fun canSendInterestToProfile(
        targetUid: String,
        alreadyInterestedUids: Set<String>,
        hasPendingOutgoing: Boolean,
        remainingDailyCooldownMs: Long
    ): Boolean {
        if (targetUid.isBlank()) return false
        if (targetUid in alreadyInterestedUids) return false
        if (hasPendingOutgoing) return false
        if (remainingDailyCooldownMs > 0L) return false
        return true
    }

    fun formatCooldownDuration(remainingMs: Long, isNepali: Boolean): String {
        val totalMinutes = ((remainingMs + 59_999L) / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (isNepali) {
            when {
                hours > 0L && minutes > 0L -> "${hours} घण्टा ${minutes} मिनेट"
                hours > 0L -> "${hours} घण्टा"
                else -> "${minutes} मिनेट"
            }
        } else {
            when {
                hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
                hours > 0L -> "${hours}h"
                else -> "${minutes}m"
            }
        }
    }
}
