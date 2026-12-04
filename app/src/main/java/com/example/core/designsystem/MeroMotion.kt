package com.example.core.designsystem

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.roundToInt

/**
 * Refresh-rate-adaptive motion specification for SummerShot 9.1.
 * Calibrates spring physics and tween durations cleanly across 60Hz, 90Hz, and 120Hz+ panels
 * while respecting system/user reduced-motion settings without frame drops or excess battery draw.
 */
@Immutable
data class MeroMotionConfig(
    val refreshRateHz: Float = 60f,
    val reducedMotion: Boolean = false
) {
    val isHighRefresh: Boolean get() = refreshRateHz >= 85f

    /**
     * High-refresh screens render crisper frame-by-frame motion cleanly with slightly tighter,
     * responsive durations; 60Hz uses smooth classic timing.
     */
    val shortDurationMs: Int
        get() = when {
            reducedMotion -> 0
            refreshRateHz >= 115f -> 150
            refreshRateHz >= 85f -> 165
            else -> 185
        }

    val standardDurationMs: Int
        get() = when {
            reducedMotion -> 0
            refreshRateHz >= 115f -> 200
            refreshRateHz >= 85f -> 215
            else -> 235
        }

    fun <T> bouncySpring(
        dampingRatio: Float = if (isHighRefresh) 0.56f else 0.62f,
        stiffness: Float = if (isHighRefresh) Spring.StiffnessMedium else Spring.StiffnessMediumLow
    ): SpringSpec<T> = if (reducedMotion) {
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh)
    } else {
        spring(dampingRatio = dampingRatio, stiffness = stiffness)
    }

    fun <T> smoothTween(durationMs: Int = shortDurationMs): TweenSpec<T> =
        tween(
            durationMillis = if (reducedMotion) 0 else durationMs,
            easing = FastOutSlowInEasing
        )
}

val LocalMeroMotionConfig = staticCompositionLocalOf { MeroMotionConfig() }

/**
 * Subtle bouncy press-and-release feedback using GPU-accelerated graphicsLayer scaling only.
 * Zero layout remeasurement, safe across 60Hz–120Hz+.
 */
fun Modifier.meroBouncyPress(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.955f
): Modifier = composed {
    val motion = LocalMeroMotionConfig.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val targetScale = if (enabled && isPressed && !motion.reducedMotion) pressedScale else 1f
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (isPressed) {
            tween(durationMillis = if (motion.reducedMotion) 0 else 75, easing = FastOutSlowInEasing)
        } else {
            motion.bouncySpring(
                dampingRatio = if (motion.isHighRefresh) 0.52f else 0.58f,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "mero_bouncy_press"
    )
    if (motion.reducedMotion) {
        this
    } else {
        this.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    }
}

/**
 * Playful, subtle micro-wiggle impulse when [trigger] toggles to true (e.g., tab selected or chip tapped),
 * damped smoothly back to 0 degrees without endless loops.
 */
fun Modifier.meroMicroWiggle(
    trigger: Any?,
    enabled: Boolean = true,
    maxAngleDeg: Float = 4.5f
): Modifier = composed {
    val motion = LocalMeroMotionConfig.current
    val rotation = remember { Animatable(0f) }

    LaunchedEffect(trigger, enabled, motion.reducedMotion) {
        if (!enabled || motion.reducedMotion) {
            rotation.snapTo(0f)
            return@LaunchedEffect
        }
        // Only trigger after non-null/truthy toggle
        if (trigger == true || trigger is Int && trigger > 0) {
            rotation.snapTo(-maxAngleDeg)
            rotation.animateTo(
                targetValue = 0f,
                animationSpec = motion.bouncySpring(
                    dampingRatio = 0.38f,
                    stiffness = if (motion.isHighRefresh) 620f else 520f
                )
            )
        }
    }

    if (motion.reducedMotion) {
        this
    } else {
        this.graphicsLayer {
            rotationZ = rotation.value
        }
    }
}

/**
 * Crisp horizontal + subtle scale/fade transition for sub-screens respecting [MeroMotionConfig].
 */
fun <S> meroSubRouteTransition(
    motion: MeroMotionConfig,
    isForward: Boolean
): AnimatedContentTransitionScope<S>.() -> ContentTransform = {
    if (motion.reducedMotion) {
        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
    } else {
        val dur = motion.standardDurationMs
        val shiftDivisor = 6
        if (isForward) {
            (slideInHorizontally(tween(dur, easing = FastOutSlowInEasing)) { it / shiftDivisor } +
                fadeIn(tween(dur)) +
                scaleIn(initialScale = 0.985f, animationSpec = tween(dur))) togetherWith
                (slideOutHorizontally(tween(dur, easing = FastOutSlowInEasing)) { -it / shiftDivisor } +
                    fadeOut(tween((dur * 0.78f).roundToInt())))
        } else {
            (slideInHorizontally(tween(dur, easing = FastOutSlowInEasing)) { -it / shiftDivisor } +
                fadeIn(tween(dur))) togetherWith
                (slideOutHorizontally(tween(dur, easing = FastOutSlowInEasing)) { it / shiftDivisor } +
                    fadeOut(tween((dur * 0.78f).roundToInt())) +
                    scaleOut(targetScale = 0.985f, animationSpec = tween(dur)))
        }
    }
}

/**
 * Lightweight tab cross-fade with gentle vertical settle calibrated to device Hz.
 */
fun <S> meroTabTransition(
    motion: MeroMotionConfig
): AnimatedContentTransitionScope<S>.() -> ContentTransform = {
    if (motion.reducedMotion) {
        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
    } else {
        val enterDur = motion.shortDurationMs
        val exitDur = (enterDur * 0.75f).roundToInt()
        (fadeIn(tween(enterDur, easing = FastOutSlowInEasing)) +
            scaleIn(initialScale = 0.988f, animationSpec = tween(enterDur, easing = FastOutSlowInEasing))) togetherWith
            fadeOut(tween(exitDur, easing = FastOutSlowInEasing))
    }
}
