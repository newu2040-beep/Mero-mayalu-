package com.example.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.core.data.MeroMayaluRepository
import com.example.core.data.PreferencesRepository
import com.example.core.domain.ScheduledMessage
import com.example.core.localization.AppLanguage
import com.example.core.media.TrustedClock
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

object CustomScheduleManager {
    private const val ACTION_RUN_SCHEDULED_TASKS = "com.example.ACTION_RUN_SCHEDULED_TASKS"
    private const val UNIQUE_WORK_NAME = "mero_mayalu_scheduled_tasks_work"

    private fun networkConstraints(): Constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun scheduleCheckAt(context: Context, targetTimeMs: Long, requestCodeSeed: String) {
        val now = TrustedClock.currentTrustedTimeMs().coerceAtLeast(System.currentTimeMillis())
        val delayMs = (targetTimeMs - now).coerceAtLeast(1_500L)

        // 1. Schedule WorkManager OneTimeWorkRequest with network constraint & exponential backoff
        val workRequest = OneTimeWorkRequestBuilder<ScheduledTasksWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(networkConstraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30L, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            workRequest
        )

        // 2. Schedule Doze-friendly setAndAllowWhileIdle alarm (no exact-alarm permission needed)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, CustomScheduleReceiver::class.java).apply {
            action = ACTION_RUN_SCHEDULED_TASKS
        }
        val reqCode = 6000 + (requestCodeSeed.hashCode() and 0x0FFF)
        val pending = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + delayMs,
                pending
            )
        }
    }

    fun cancelAlarmForItem(context: Context, requestCodeSeed: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, CustomScheduleReceiver::class.java).apply {
            action = ACTION_RUN_SCHEDULED_TASKS
        }
        val reqCode = 6000 + (requestCodeSeed.hashCode() and 0x0FFF)
        val pending = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            runCatching { alarmManager.cancel(pending) }
        }
    }

    fun enqueueImmediateCheck(context: Context) {
        val workRequest = OneTimeWorkRequestBuilder<ScheduledTasksWorker>()
            .setConstraints(networkConstraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30L, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
    }

    fun formatScheduledPreview(msg: ScheduledMessage): String {
        val caption = msg.text.trim()
        return when (msg.type.uppercase()) {
            "IMAGE" -> if (caption.isNotBlank()) "📷 $caption" else "📷 Photo"
            "VIDEO" -> if (caption.isNotBlank()) "🎬 $caption" else "🎬 Video"
            "VOICE" -> if (caption.isNotBlank()) "🎤 $caption" else "🎤 Voice Note"
            else -> caption
        }
    }
}

class CustomScheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        CustomScheduleManager.enqueueImmediateCheck(context.applicationContext)
    }
}

class ScheduledTasksWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val uid = Firebase.auth.currentUser?.uid ?: return Result.success()
        val prefs = runCatching {
            PreferencesRepository(applicationContext).preferencesFlow.first()
        }.getOrNull() ?: return Result.success()
        val isNepali = prefs.language == AppLanguage.NEPALI
        val repo = MeroMayaluRepository(applicationContext)
        val nowMs = TrustedClock.currentTrustedTimeMs().coerceAtLeast(System.currentTimeMillis())
        var shouldRetry = false

        // 1. Process due scheduled chat messages (text + photo/video/voice media)
        val scheduledMsgs = runCatching { repo.fetchPendingScheduledMessagesOnce(uid) }.getOrDefault(emptyList())
        scheduledMsgs
            .filter { (it.status == "PENDING" || it.status == "SENDING") && it.scheduledForMs <= nowMs }
            .forEach { msg ->
                val outcome = runCatching {
                    repo.dispatchScheduledMessage(msg, applicationContext)
                }.getOrDefault(MeroMayaluRepository.DispatchOutcome.RETRY)
                when (outcome) {
                    MeroMayaluRepository.DispatchOutcome.SENT -> {
                        MeroNotificationHelper.showScheduledMessageSentNotification(
                            context = applicationContext,
                            partnerName = msg.partnerName,
                            preview = CustomScheduleManager.formatScheduledPreview(msg),
                            isNepali = isNepali,
                            quietHoursEnabled = false,
                            ringtoneId = prefs.messageRingtoneId,
                            customRingtoneUri = prefs.messageCustomRingtoneUri
                        )
                    }
                    MeroMayaluRepository.DispatchOutcome.RETRY -> {
                        shouldRetry = true
                    }
                    else -> Unit
                }
            }

        // 2. Process due custom event reminders
        val reminders = runCatching { repo.fetchPendingCustomRemindersOnce(uid) }.getOrDefault(emptyList())
        reminders
            .filter { !it.triggered && it.remindAtMs <= nowMs }
            .forEach { rem ->
                runCatching {
                    repo.markCustomReminderTriggered(rem.id)
                    MeroNotificationHelper.showCustomEventReminderNotification(
                        context = applicationContext,
                        reminderId = rem.id,
                        titleText = rem.title,
                        notes = rem.notes,
                        category = rem.category,
                        isNepali = isNepali,
                        quietHoursEnabled = false,
                        ringtoneId = prefs.notificationRingtoneId,
                        customRingtoneUri = prefs.notificationCustomRingtoneUri
                    )
                }
            }

        // 3. Re-arm earliest remaining pending item if any exist in the future
        val nextScheduledMs = scheduledMsgs
            .filter { it.status == "PENDING" && it.scheduledForMs > nowMs }
            .minOfOrNull { it.scheduledForMs }
        val nextReminderMs = reminders
            .filter { !it.triggered && it.remindAtMs > nowMs }
            .minOfOrNull { it.remindAtMs }
        val earliestNext = listOfNotNull(nextScheduledMs, nextReminderMs).minOrNull()
        if (earliestNext != null) {
            CustomScheduleManager.scheduleCheckAt(
                context = applicationContext,
                targetTimeMs = earliestNext,
                requestCodeSeed = "next_due"
            )
        }
        return if (shouldRetry) Result.retry() else Result.success()
    }
}
