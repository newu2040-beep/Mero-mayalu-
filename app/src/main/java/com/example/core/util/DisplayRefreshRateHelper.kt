package com.example.core.util

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.Display
import kotlin.math.roundToInt

/**
 * Snapshot of the active display's refresh-rate capabilities and current power-saver posture.
 */
data class DisplayRefreshInfo(
    val activeHz: Float = 60f,
    val maxSupportedHz: Float = 60f,
    val supportedRatesHz: List<Int> = listOf(60),
    val isPowerSaveMode: Boolean = false,
    val highRefreshApplied: Boolean = false
) {
    val activeHzInt: Int get() = activeHz.roundToInt().coerceAtLeast(60)
    val maxSupportedHzInt: Int get() = maxSupportedHz.roundToInt().coerceAtLeast(60)
    val supportsHighRefresh: Boolean get() = maxSupportedHzInt >= 75
    val supportedRatesSummary: String
        get() = supportedRatesHz.sorted().joinToString(" / ") { "${it}Hz" }
}

/**
 * Queries supported display refresh modes (60Hz, 90Hz, 120Hz, etc.), listens to display &
 * battery-saver changes, and applies the highest safe matching refresh rate by default without
 * forcing unnecessary GPU wakeups or causing battery drain during battery saver.
 */
object DisplayRefreshRateHelper {

    fun inspect(context: Context, activity: Activity? = null): DisplayRefreshInfo {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
        val display = resolveDisplay(context, activity) ?: return DisplayRefreshInfo(isPowerSaveMode = isPowerSave)

        val currentMode = runCatching { display.mode }.getOrNull()
        val activeHz = currentMode?.refreshRate ?: runCatching { display.refreshRate }.getOrDefault(60f)

        val allModes = runCatching { display.supportedModes.toList() }.getOrDefault(emptyList())
        val sameResolutionModes = if (currentMode != null) {
            allModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }.ifEmpty { allModes }
        } else {
            allModes
        }

        val rates = sameResolutionModes
            .map { it.refreshRate.roundToInt() }
            .filter { it in 48..240 }
            .distinct()
            .sortedDescending()
            .ifEmpty { listOf(activeHz.roundToInt().coerceIn(60, 240)) }

        val maxSupported = sameResolutionModes.maxOfOrNull { it.refreshRate } ?: activeHz
        val preferredModeId = activity?.window?.attributes?.preferredDisplayModeId ?: 0
        val highApplied = preferredModeId != 0 && activeHz >= 75f && !isPowerSave

        return DisplayRefreshInfo(
            activeHz = activeHz,
            maxSupportedHz = maxSupported.coerceAtLeast(activeHz),
            supportedRatesHz = rates,
            isPowerSaveMode = isPowerSave,
            highRefreshApplied = highApplied
        )
    }

    /**
     * Requests the highest refresh-rate display mode matching the active physical resolution when
     * [autoHighRefreshRate] is true and device Battery Saver is off; otherwise falls back cleanly
     * to the OS default (`preferredDisplayModeId = 0`) to preserve battery and avoid thermal load.
     */
    fun applyWindowRefreshRate(
        activity: Activity?,
        autoHighRefreshRate: Boolean
    ): DisplayRefreshInfo {
        if (activity == null) return DisplayRefreshInfo()
        val window = activity.window ?: return inspect(activity, activity)
        val powerManager = activity.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
        val display = resolveDisplay(activity, activity) ?: return inspect(activity, activity)

        val currentMode = runCatching { display.mode }.getOrNull()
        val supported = runCatching { display.supportedModes.toList() }.getOrDefault(emptyList())
        val matchingModes = if (currentMode != null) {
            supported.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }.ifEmpty { supported }
        } else {
            supported
        }

        val desiredModeId = if (autoHighRefreshRate && !isPowerSave) {
            // Respect system peak while unlocking 90Hz/120Hz+ modes smoothly
            matchingModes.maxByOrNull { it.refreshRate }?.modeId ?: 0
        } else {
            0
        }

        val attrs = window.attributes
        if (attrs.preferredDisplayModeId != desiredModeId) {
            attrs.preferredDisplayModeId = desiredModeId
            runCatching { window.attributes = attrs }
        }

        return inspect(activity, activity)
    }

    fun registerListeners(
        context: Context,
        onEnvironmentChanged: () -> Unit
    ): () -> Unit {
        val appContext = context.applicationContext
        val displayManager = appContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val handler = Handler(Looper.getMainLooper())

        val displayListener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = onEnvironmentChanged()
            override fun onDisplayRemoved(displayId: Int) = onEnvironmentChanged()
            override fun onDisplayChanged(displayId: Int) = onEnvironmentChanged()
        }
        runCatching { displayManager?.registerDisplayListener(displayListener, handler) }

        val powerReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                onEnvironmentChanged()
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(powerReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                appContext.registerReceiver(powerReceiver, filter)
            }
        }

        return {
            runCatching { displayManager?.unregisterDisplayListener(displayListener) }
            runCatching { appContext.unregisterReceiver(powerReceiver) }
        }
    }

    private fun resolveDisplay(context: Context, activity: Activity?): Display? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val actDisplay = runCatching { activity?.display }.getOrNull()
            if (actDisplay != null) return actDisplay
        }
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        return runCatching { dm?.getDisplay(Display.DEFAULT_DISPLAY) }.getOrNull()
    }
}
