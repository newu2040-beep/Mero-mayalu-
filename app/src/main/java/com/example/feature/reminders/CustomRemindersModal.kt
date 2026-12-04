package com.example.feature.reminders

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.MeroSoundAndHapticHelper
import com.example.core.designsystem.LocalMeroColors
import com.example.core.designsystem.MeroButton
import com.example.core.designsystem.MeroCard
import com.example.core.designsystem.MeroChip
import com.example.core.designsystem.MeroEmptyState
import com.example.core.designsystem.MeroIconButton
import com.example.core.designsystem.MeroInput
import com.example.core.designsystem.MeroRadius
import com.example.core.designsystem.MeroScreenBackground
import com.example.core.designsystem.MeroSecondaryButton
import com.example.core.designsystem.MeroSpacing
import com.example.core.designsystem.MeroTopBar
import com.example.core.designsystem.MeroType
import com.example.core.domain.CustomEventReminder
import com.example.core.localization.AppLanguage
import com.example.core.localization.AppStrings
import com.example.core.media.CustomDurationUnit
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class ReminderTimingMode { PRESET, CUSTOM_DELAY, EXACT_DATE_TIME }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomRemindersModal(
    language: AppLanguage,
    reminders: List<CustomEventReminder>,
    isBusy: Boolean,
    hapticEnabled: Boolean,
    onCreateReminder: (title: String, notes: String, category: String, remindAtMs: Long, onDone: () -> Unit) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMeroColors.current
    val context = LocalContext.current
    val s = AppStrings.forLanguage(language)
    val isNe = language == AppLanguage.NEPALI

    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Meetup") }
    var timingMode by remember { mutableStateOf(ReminderTimingMode.PRESET) }
    var selectedPresetMinutes by remember { mutableIntStateOf(15) }
    var customAmountText by remember { mutableStateOf("30") }
    var customUnit by remember { mutableStateOf(CustomDurationUnit.MINUTES) }
    var exactTargetMs by remember { mutableLongStateOf(System.currentTimeMillis() + 3600_000L) }
    var formError by remember { mutableStateOf<String?>(null) }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val categories = remember {
        listOf(
            "Meetup" to "भेटघाट",
            "Call" to "कल",
            "Festival" to "चाडपर्व",
            "Special" to "विशेष"
        )
    }

    val presetsMinutes = remember {
        listOf(
            1 to Pair("1 min", "१ मिनेट"),
            5 to Pair("5 min", "५ मिनेट"),
            15 to Pair("15 min", "१५ मिनेट"),
            60 to Pair("1 hour", "१ घण्टा"),
            180 to Pair("3 hours", "३ घण्टा"),
            1440 to Pair("1 day", "१ दिन")
        )
    }

    fun openExactDateTimePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = exactTargetMs.coerceAtLeast(System.currentTimeMillis() + 60_000L) }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                cal.set(Calendar.YEAR, year)
                cal.set(Calendar.MONTH, month)
                cal.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                TimePickerDialog(
                    context,
                    { _, hourOfDay, minute ->
                        cal.set(Calendar.HOUR_OF_DAY, hourOfDay)
                        cal.set(Calendar.MINUTE, minute)
                        cal.set(Calendar.SECOND, 0)
                        exactTargetMs = cal.timeInMillis
                        formError = null
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    false
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        MeroScreenBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .testTag("custom_reminders_modal")
            ) {
            MeroTopBar(
                title = s.customRemindersTitle,
                leadingAction = {
                    MeroIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = s.back,
                        onClick = onDismiss,
                        testTag = "reminders_close_button"
                    )
                }
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(MeroSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(MeroSpacing.lg)
            ) {
                MeroCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.addCustomReminderCta,
                                style = MeroType.Heading.copy(color = colors.text)
                            )
                            Text(
                                text = s.customRemindersSubtitle,
                                style = MeroType.Caption.copy(color = colors.textMuted)
                            )
                        }
                    }

                    MeroInput(
                        label = if (isNe) "इभेन्ट शीर्षक *" else "Event Title *",
                        value = title,
                        onValueChange = {
                            if (it.length <= 140) title = it
                            formError = null
                        },
                        placeholder = if (isNe) "जस्तै: बेलुका ७ बजे चिया र कल" else "e.g., Evening Chai & Call at 7 PM",
                        error = formError,
                        testTag = "reminder_title_input"
                    )

                    MeroInput(
                        label = if (isNe) "टिप्पणी (ऐच्छिक)" else "Notes (Optional)",
                        value = notes,
                        onValueChange = { if (it.length <= 500) notes = it },
                        placeholder = if (isNe) "विशेष विवरण थप्नुहोस्..." else "Add meetup or reminder details...",
                        singleLine = false,
                        testTag = "reminder_notes_input"
                    )

                    Text(
                        text = if (isNe) "वर्ग छान्नुहोस्" else "Category",
                        style = MeroType.Caption.copy(color = colors.textMuted, fontWeight = FontWeight.Medium)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs)
                    ) {
                        categories.forEach { (id, neLabel) ->
                            MeroChip(
                                label = if (isNe) neLabel else id,
                                selected = category == id,
                                onClick = { category = id },
                                testTag = "reminder_category_$id"
                            )
                        }
                    }

                    Text(
                        text = if (isNe) "रिमाइन्डर समय छान्नुहोस्" else "When to Remind",
                        style = MeroType.Caption.copy(color = colors.textMuted, fontWeight = FontWeight.Medium)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MeroChip(
                            label = if (isNe) "छिटो" else "Quick",
                            selected = timingMode == ReminderTimingMode.PRESET,
                            onClick = { timingMode = ReminderTimingMode.PRESET },
                            modifier = Modifier.weight(1f),
                            testTag = "reminder_mode_preset"
                        )
                        MeroChip(
                            label = if (isNe) "कस्टम अवधि" else "Custom",
                            selected = timingMode == ReminderTimingMode.CUSTOM_DELAY,
                            onClick = { timingMode = ReminderTimingMode.CUSTOM_DELAY },
                            modifier = Modifier.weight(1f),
                            testTag = "reminder_mode_custom"
                        )
                        MeroChip(
                            label = if (isNe) "मिति/समय" else "Date & Time",
                            selected = timingMode == ReminderTimingMode.EXACT_DATE_TIME,
                            onClick = { timingMode = ReminderTimingMode.EXACT_DATE_TIME },
                            modifier = Modifier.weight(1f),
                            testTag = "reminder_mode_exact"
                        )
                    }

                    when (timingMode) {
                        ReminderTimingMode.PRESET -> {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs)
                            ) {
                                presetsMinutes.forEach { (mins, labels) ->
                                    MeroChip(
                                        label = if (isNe) labels.second else labels.first,
                                        selected = selectedPresetMinutes == mins,
                                        onClick = { selectedPresetMinutes = mins },
                                        testTag = "reminder_preset_$mins"
                                    )
                                }
                            }
                        }
                        ReminderTimingMode.CUSTOM_DELAY -> {
                            MeroInput(
                                label = if (isNe) "अवधि संख्या" else "Delay Amount",
                                value = customAmountText,
                                onValueChange = { raw ->
                                    customAmountText = raw.filter { it.isDigit() }.take(4)
                                    formError = null
                                },
                                placeholder = "30",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                testTag = "reminder_custom_amount_input"
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs)
                            ) {
                                CustomDurationUnit.entries.forEach { unit ->
                                    MeroChip(
                                        label = if (isNe) unit.labelNe else unit.labelEn,
                                        selected = customUnit == unit,
                                        onClick = { customUnit = unit },
                                        testTag = "reminder_custom_unit_${unit.name.lowercase()}"
                                    )
                                }
                            }
                        }
                        ReminderTimingMode.EXACT_DATE_TIME -> {
                            val formattedExact = remember(exactTargetMs) {
                                SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault()).format(Date(exactTargetMs))
                            }
                            MeroSecondaryButton(
                                text = formattedExact,
                                leadingIcon = Icons.Filled.DateRange,
                                onClick = { openExactDateTimePicker() },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "reminder_pick_exact_datetime"
                            )
                        }
                    }

                    MeroButton(
                        text = s.addCustomReminderCta,
                        leadingIcon = Icons.Filled.Schedule,
                        isLoading = isBusy,
                        onClick = {
                            val cleanTitle = title.trim()
                            if (cleanTitle.isEmpty()) {
                                formError = if (isNe) "इभेन्ट शीर्षक लेख्नुहोस्।" else "Please enter an event title."
                                return@MeroButton
                            }
                            val targetMs = when (timingMode) {
                                ReminderTimingMode.PRESET -> System.currentTimeMillis() + selectedPresetMinutes * 60_000L
                                ReminderTimingMode.CUSTOM_DELAY -> {
                                    val amt = customAmountText.trim().toLongOrNull() ?: 0L
                                    if (amt <= 0L) {
                                        formError = if (isNe) "कम्तीमा १ राख्नुहोस्।" else "Enter 1 or greater."
                                        return@MeroButton
                                    }
                                    System.currentTimeMillis() + amt * customUnit.secondsPerUnit * 1000L
                                }
                                ReminderTimingMode.EXACT_DATE_TIME -> {
                                    if (exactTargetMs <= System.currentTimeMillis() + 5_000L) {
                                        formError = if (isNe) "भविष्यको मिति र समय छान्नुहोस्।" else "Please choose a future date and time."
                                        return@MeroButton
                                    }
                                    exactTargetMs
                                }
                            }
                            MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                            onCreateReminder(cleanTitle, notes.trim(), category, targetMs) {
                                title = ""
                                notes = ""
                                formError = null
                            }
                        },
                        testTag = "save_custom_reminder_button"
                    )
                }

                // Existing Reminders List
                MeroCard {
                    Text(
                        text = if (isNe) "तपाईंको रिमाइन्डर सूची (${reminders.size})" else "Your Event Reminders (${reminders.size})",
                        style = MeroType.Heading.copy(color = colors.text)
                    )
                    if (reminders.isEmpty()) {
                        MeroEmptyState(
                            icon = Icons.Filled.DateRange,
                            title = if (isNe) "कुनै कस्टम रिमाइन्डर छैन" else "No Custom Reminders Yet",
                            body = if (isNe) "माथिबाट भेटघाट, कल वा विशेष दिनको रिमाइन्डर थप्नुहोस्।" else "Create a custom event reminder above to get notified automatically."
                        )
                    } else {
                        reminders.forEach { rem ->
                            val dateFormatted = remember(rem.remindAtMs) {
                                SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(rem.remindAtMs))
                            }
                            val remainingSec = ((rem.remindAtMs - nowMs) / 1000L).coerceAtLeast(0L)
                            val statusText = when {
                                rem.triggered -> if (isNe) "सूचना पठाइयो" else "Notified"
                                remainingSec < 60L -> if (isNe) "${remainingSec} सेकेन्ड बाँकी" else "In ${remainingSec}s"
                                remainingSec < 3600L -> if (isNe) "${remainingSec / 60} मिनेट बाँकी" else "In ${remainingSec / 60}m"
                                else -> if (isNe) "${remainingSec / 3600} घण्टा बाँकी" else "In ${remainingSec / 3600}h"
                            }
                            Surface(
                                shape = RoundedCornerShape(MeroRadius.small),
                                color = colors.surface2,
                                border = BorderStroke(1.dp, if (rem.triggered) colors.success else colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(MeroSpacing.md)
                                ) {
                                    Icon(
                                        imageVector = if (rem.triggered) Icons.Filled.CheckCircle else Icons.Filled.Notifications,
                                        contentDescription = null,
                                        tint = if (rem.triggered) colors.success else colors.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = rem.title,
                                            style = MeroType.Body.copy(color = colors.text, fontWeight = FontWeight.Medium),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (rem.notes.isNotBlank()) {
                                            Text(
                                                text = rem.notes,
                                                style = MeroType.Caption.copy(color = colors.textMuted),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "${rem.category} · $dateFormatted · $statusText",
                                            style = MeroType.Caption.copy(
                                                color = if (rem.triggered) colors.success else colors.primary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        )
                                    }
                                    MeroIconButton(
                                        icon = Icons.Filled.Delete,
                                        contentDescription = "Delete reminder",
                                        tint = colors.danger,
                                        onClick = { onDeleteReminder(rem.id) },
                                        testTag = "delete_reminder_${rem.id}"
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(MeroSpacing.xl))
            }
            }
        }
    }
}
