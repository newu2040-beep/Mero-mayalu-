package com.example.core.designsystem

import android.graphics.BitmapFactory
import android.os.Build
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.domain.ChatMessage
import com.example.core.media.MeroStorageMediaManager
import com.example.core.util.MediaFormatters
import com.example.core.util.MediaHelper
import java.io.File

/**
 * Global adaptive background canvas rendered behind screens so Neumorphism, Glassmorphism,
 * and Creamy Aesthetic styles each deliver an unmistakable, cohesive atmosphere.
 */
@Composable
fun MeroScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalMeroColors.current
    val uiStyle = LocalMeroUiStyle.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        when (uiStyle) {
            MeroUiStyle.GLASSMORPHISM -> {
                val topGlow = colors.primary.copy(alpha = if (colors.isDark) 0.34f else 0.24f)
                val midGlow = lerp(colors.primary, colors.success, 0.45f)
                    .copy(alpha = if (colors.isDark) 0.22f else 0.18f)
                val lowerGlow = lerp(colors.primary, colors.surface2, 0.6f)
                    .copy(alpha = if (colors.isDark) 0.28f else 0.22f)
                val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.blur(56.dp)
                } else {
                    Modifier
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    colors.bg,
                                    lerp(colors.bg, colors.surface2, 0.55f),
                                    colors.bg
                                )
                            )
                        )
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurMod)
                ) {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(topGlow, Color.Transparent),
                            center = Offset(w * 0.16f, h * 0.14f),
                            radius = w * 0.62f
                        ),
                        radius = w * 0.62f,
                        center = Offset(w * 0.16f, h * 0.14f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(midGlow, Color.Transparent),
                            center = Offset(w * 0.88f, h * 0.42f),
                            radius = w * 0.58f
                        ),
                        radius = w * 0.58f,
                        center = Offset(w * 0.88f, h * 0.42f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(lowerGlow, Color.Transparent),
                            center = Offset(w * 0.28f, h * 0.86f),
                            radius = w * 0.65f
                        ),
                        radius = w * 0.65f,
                        center = Offset(w * 0.28f, h * 0.86f)
                    )
                }
            }
            MeroUiStyle.NEUMORPHISM -> {
                val highlight = Color.White.copy(alpha = if (colors.isDark) 0.04f else 0.35f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(highlight, colors.bg, lerp(colors.bg, Color.Black, 0.03f)),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        )
                    )
                }
            }
            MeroUiStyle.CREAMY_AESTHETIC -> {
                val creamAccent = lerp(colors.surface, colors.primary, 0.05f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(creamAccent, colors.bg, colors.bg)
                        )
                    )
                }
            }
        }
        content()
    }
}

/**
 * Shared style-aware surface modifier that applies 3D Neumorphic extrusion/inset shadows,
 * Glassmorphic translucent frost + specular border, or Creamy soft elevation depending on [LocalMeroUiStyle].
 */
@Composable
fun Modifier.meroStyledSurface(
    cornerRadius: Dp = MeroRadius.card,
    isInset: Boolean = false,
    fillColor: Color? = null,
    borderColor: Color? = null
): Modifier {
    val colors = LocalMeroColors.current
    val uiStyle = LocalMeroUiStyle.current
    val effectiveFill = fillColor ?: if (isInset) colors.surface2 else colors.surface
    val effectiveBorder = borderColor ?: colors.border
    val shape = RoundedCornerShape(cornerRadius)

    return when (uiStyle) {
        MeroUiStyle.NEUMORPHISM -> {
            val lightShadow = Color.White.copy(alpha = if (colors.isDark) 0.08f else 0.80f)
            val darkShadow = Color.Black.copy(alpha = if (colors.isDark) 0.44f else 0.14f)
            this
                .drawBehind {
                    val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
                    if (!isInset) {
                        val dFar = 5.dp.toPx()
                        val dNear = 2.dp.toPx()
                        drawRoundRect(
                            color = darkShadow.copy(alpha = darkShadow.alpha * 0.55f),
                            topLeft = Offset(dFar, dFar),
                            size = size,
                            cornerRadius = cr
                        )
                        drawRoundRect(
                            color = darkShadow,
                            topLeft = Offset(dNear, dNear),
                            size = size,
                            cornerRadius = cr
                        )
                        drawRoundRect(
                            color = lightShadow.copy(alpha = lightShadow.alpha * 0.55f),
                            topLeft = Offset(-dFar, -dFar),
                            size = size,
                            cornerRadius = cr
                        )
                        drawRoundRect(
                            color = lightShadow,
                            topLeft = Offset(-dNear, -dNear),
                            size = size,
                            cornerRadius = cr
                        )
                    }
                    drawRoundRect(
                        color = effectiveFill,
                        size = size,
                        cornerRadius = cr
                    )
                    if (isInset) {
                        val strokeW = 1.5.dp.toPx()
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(darkShadow, Color.Transparent, lightShadow),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            ),
                            size = Size(size.width, size.height),
                            cornerRadius = cr,
                            style = Stroke(width = strokeW)
                        )
                    } else {
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(lightShadow, effectiveBorder, darkShadow.copy(alpha = 0.08f)),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            ),
                            size = size,
                            cornerRadius = cr,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
                .clip(shape)
        }
        MeroUiStyle.GLASSMORPHISM -> {
            val sheenTop = Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.34f)
            val sheenBot = Color.White.copy(alpha = if (colors.isDark) 0.02f else 0.06f)
            val rimTop = Color.White.copy(alpha = if (colors.isDark) 0.30f else 0.88f)
            this
                .shadow(
                    elevation = if (isInset) 0.dp else 4.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.12f),
                    spotColor = Color.Black.copy(alpha = 0.16f)
                )
                .clip(shape)
                .background(effectiveFill)
                .drawBehind {
                    val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
                    if (!isInset) {
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(sheenTop, sheenBot, Color.Transparent),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height * 0.7f)
                            ),
                            cornerRadius = cr
                        )
                    }
                }
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(rimTop, effectiveBorder, rimTop.copy(alpha = rimTop.alpha * 0.55f))
                    ),
                    shape = shape
                )
        }
        MeroUiStyle.CREAMY_AESTHETIC -> {
            this
                .shadow(
                    elevation = if (isInset) 0.dp else 3.dp,
                    shape = shape,
                    ambientColor = colors.primary.copy(alpha = 0.08f),
                    spotColor = Color.Black.copy(alpha = 0.08f)
                )
                .clip(shape)
                .background(effectiveFill)
                .border(1.dp, effectiveBorder, shape)
        }
    }
}

@Composable
fun MeroSurfacePanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = MeroRadius.card,
    isInset: Boolean = false,
    fillColor: Color? = null,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val styledModifier = modifier
        .meroStyledSurface(
            cornerRadius = cornerRadius,
            isInset = isInset,
            fillColor = fillColor,
            borderColor = borderColor
        )
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    Box(modifier = styledModifier, content = content)
}

@Composable
fun meroModalContainerColor(): Color {
    val colors = LocalMeroColors.current
    val uiStyle = LocalMeroUiStyle.current
    return if (uiStyle == MeroUiStyle.GLASSMORPHISM) {
        colors.surface.copy(alpha = 0.95f)
    } else {
        colors.surface
    }
}

@Composable
fun MeroButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    testTag: String = "mero_primary_button"
) {
    val colors = LocalMeroColors.current
    val uiStyle = LocalMeroUiStyle.current
    val interactionSource = remember { MutableInteractionSource() }
    val darkShadow = Color.Black.copy(alpha = if (colors.isDark) 0.42f else 0.16f)
    val lightShadow = Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.75f)
    val buttonModifier = modifier
        .fillMaxWidth()
        .height(48.dp)
        .meroBouncyPress(interactionSource = interactionSource, enabled = enabled && !isLoading, pressedScale = 0.965f)
        .let { base ->
            when {
                !enabled || isLoading -> base
                uiStyle == MeroUiStyle.NEUMORPHISM -> base.drawBehind {
                    val cr = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        color = darkShadow,
                        topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                        size = size,
                        cornerRadius = cr
                    )
                    drawRoundRect(
                        color = lightShadow,
                        topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()),
                        size = size,
                        cornerRadius = cr
                    )
                }
                uiStyle == MeroUiStyle.GLASSMORPHISM -> base.shadow(
                    elevation = 6.dp,
                    shape = RoundedCornerShape(MeroRadius.pill),
                    ambientColor = colors.primary.copy(alpha = 0.25f),
                    spotColor = colors.primary.copy(alpha = 0.30f)
                )
                else -> base.shadow(
                    elevation = 3.dp,
                    shape = RoundedCornerShape(MeroRadius.pill),
                    ambientColor = colors.primary.copy(alpha = 0.16f),
                    spotColor = colors.primary.copy(alpha = 0.18f)
                )
            }
        }
        .testTag(testTag)

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(MeroRadius.pill),
        border = if (uiStyle == MeroUiStyle.GLASSMORPHISM && enabled) {
            BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
        } else null,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            disabledContainerColor = colors.surface2,
            disabledContentColor = colors.textMuted
        ),
        contentPadding = PaddingValues(horizontal = MeroSpacing.lg),
        modifier = buttonModifier
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = colors.onPrimary,
                strokeWidth = 2.dp
            )
        } else {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(MeroSpacing.sm))
            }
            Text(
                text = text,
                style = MeroType.Body.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MeroSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    isDanger: Boolean = false,
    testTag: String = "mero_secondary_button"
) {
    val colors = LocalMeroColors.current
    val uiStyle = LocalMeroUiStyle.current
    val interactionSource = remember { MutableInteractionSource() }
    val fg = if (isDanger) colors.danger else colors.primary
    val containerFill = when (uiStyle) {
        MeroUiStyle.NEUMORPHISM -> colors.surface
        MeroUiStyle.GLASSMORPHISM -> colors.surface
        MeroUiStyle.CREAMY_AESTHETIC -> Color.Transparent
    }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(MeroRadius.pill),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) {
                if (uiStyle == MeroUiStyle.GLASSMORPHISM) colors.border else fg
            } else {
                colors.border
            }
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = containerFill,
            contentColor = fg,
            disabledContentColor = colors.textMuted
        ),
        contentPadding = PaddingValues(horizontal = MeroSpacing.lg),
        modifier = modifier
            .height(48.dp)
            .meroBouncyPress(interactionSource = interactionSource, enabled = enabled, pressedScale = 0.965f)
            .let {
                if (uiStyle == MeroUiStyle.NEUMORPHISM && enabled) {
                    it.shadow(2.dp, RoundedCornerShape(MeroRadius.pill))
                } else it
            }
            .testTag(testTag)
    ) {
        if (leadingIcon != null) {
            Icon(imageVector = leadingIcon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(MeroSpacing.sm))
        }
        Text(
            text = text,
            style = MeroType.Body.copy(fontWeight = FontWeight.Medium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MeroIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalMeroColors.current.text,
    containerColor: Color = Color.Transparent,
    enabled: Boolean = true,
    badgeCount: Int = 0,
    testTag: String = "mero_icon_button"
) {
    val colors = LocalMeroColors.current
    val uiStyle = LocalMeroUiStyle.current
    val interactionSource = remember { MutableInteractionSource() }
    var tapWiggleSeed by remember { mutableIntStateOf(0) }
    val resolvedContainer = when {
        containerColor != Color.Transparent -> containerColor
        uiStyle == MeroUiStyle.NEUMORPHISM -> colors.surface
        uiStyle == MeroUiStyle.GLASSMORPHISM -> colors.surface
        else -> Color.Transparent
    }
    val hasBorder = containerColor == Color.Transparent &&
        (uiStyle == MeroUiStyle.GLASSMORPHISM || uiStyle == MeroUiStyle.NEUMORPHISM)

    Box(modifier = modifier.meroBouncyPress(interactionSource = interactionSource, enabled = enabled, pressedScale = 0.92f)) {
        IconButton(
            onClick = {
                tapWiggleSeed++
                onClick()
            },
            enabled = enabled,
            interactionSource = interactionSource,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(resolvedContainer)
                .let { if (hasBorder) it.border(1.dp, colors.border, CircleShape) else it }
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) tint else colors.textMuted,
                modifier = Modifier
                    .size(24.dp)
                    .meroMicroWiggle(trigger = tapWiggleSeed, enabled = enabled, maxAngleDeg = 6f)
            )
        }
        if (badgeCount > 0) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-2).dp, y = 2.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(colors.primary)
            ) {
                Text(
                    text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                    style = MeroType.Caption.copy(fontWeight = FontWeight.Bold, color = colors.onPrimary),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun MeroCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = MeroSpacing.md,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val baseModifier = modifier
        .fillMaxWidth()
        .let {
            if (onClick != null) {
                it.meroBouncyPress(interactionSource = interactionSource, enabled = true, pressedScale = 0.985f)
            } else it
        }
        .meroStyledSurface(cornerRadius = MeroRadius.card)
        .let {
            if (onClick != null) {
                it.clickable(interactionSource = interactionSource, indication = androidx.compose.foundation.LocalIndication.current, onClick = onClick)
            } else it
        }
        .padding(contentPadding)
    Column(
        verticalArrangement = Arrangement.spacedBy(MeroSpacing.md),
        modifier = baseModifier,
        content = content
    )
}

@Composable
fun MeroListItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    trailingText: String? = null,
    isDanger: Boolean = false,
    testTag: String = "mero_list_item"
) {
    val colors = LocalMeroColors.current
    val fg = if (isDanger) colors.danger else colors.text
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.md),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(MeroRadius.small))
            .clickable(onClick = onClick)
            .padding(horizontal = MeroSpacing.sm, vertical = MeroSpacing.sm)
            .testTag(testTag)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (isDanger) colors.danger else colors.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MeroType.Body.copy(fontWeight = FontWeight.Medium, color = fg),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MeroType.Caption.copy(color = colors.textMuted),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                style = MeroType.Caption.copy(color = colors.textMuted),
                maxLines = 1
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
fun MeroInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    error: String? = null,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    testTag: String = "mero_input"
) {
    val colors = LocalMeroColors.current
    val uiStyle = LocalMeroUiStyle.current
    val fontFamily = LocalMeroFontFamily.current
    val containerColor = when (uiStyle) {
        MeroUiStyle.NEUMORPHISM -> colors.surface2
        MeroUiStyle.GLASSMORPHISM -> colors.surface2
        MeroUiStyle.CREAMY_AESTHETIC -> colors.surface
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MeroType.Caption.copy(fontWeight = FontWeight.Medium, color = colors.text),
            maxLines = 2
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = TextStyle(fontFamily = fontFamily, fontSize = 16.sp, color = colors.textMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            textStyle = TextStyle(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = colors.text
            ),
            singleLine = singleLine,
            maxLines = maxLines,
            isError = error != null,
            keyboardOptions = keyboardOptions,
            shape = RoundedCornerShape(MeroRadius.small),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = containerColor,
                unfocusedContainerColor = containerColor,
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.border,
                errorBorderColor = colors.danger,
                cursorColor = colors.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag(testTag)
        )
        if (error != null) {
            Text(
                text = error,
                style = MeroType.Caption.copy(color = colors.danger),
                maxLines = 2
            )
        }
    }
}

@Composable
fun MeroChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    testTag: String = "mero_chip"
) {
    val colors = LocalMeroColors.current
    val uiStyle = LocalMeroUiStyle.current
    val motion = LocalMeroMotionConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val unselectedBg = when (uiStyle) {
        MeroUiStyle.NEUMORPHISM -> colors.surface
        MeroUiStyle.GLASSMORPHISM -> colors.surface2
        MeroUiStyle.CREAMY_AESTHETIC -> colors.surface2
    }
    val bg by animateColorAsState(
        targetValue = if (selected) colors.primary else unselectedBg,
        animationSpec = motion.smoothTween(),
        label = "chip_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.onPrimary else colors.text,
        animationSpec = motion.smoothTween(),
        label = "chip_fg"
    )
    val chipScale by animateFloatAsState(
        targetValue = if (selected && !motion.reducedMotion) 1.03f else 1f,
        animationSpec = motion.bouncySpring(dampingRatio = 0.52f),
        label = "chip_selected_scale"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .meroBouncyPress(interactionSource = interactionSource, enabled = true, pressedScale = 0.94f)
            .graphicsLayer {
                scaleX = chipScale
                scaleY = chipScale
            }
            .let { base ->
                if (!selected && uiStyle == MeroUiStyle.NEUMORPHISM) {
                    base.shadow(2.dp, RoundedCornerShape(MeroRadius.pill))
                } else base
            }
            .clip(RoundedCornerShape(MeroRadius.pill))
            .background(bg)
            .border(1.dp, if (selected) colors.primary else colors.border, RoundedCornerShape(MeroRadius.pill))
            .clickable(interactionSource = interactionSource, indication = androidx.compose.foundation.LocalIndication.current, onClick = onClick)
            .padding(horizontal = MeroSpacing.md, vertical = MeroSpacing.sm)
            .testTag(testTag)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier
                    .size(20.dp)
                    .meroMicroWiggle(trigger = selected, enabled = selected, maxAngleDeg = 5.5f)
            )
            Spacer(Modifier.width(MeroSpacing.xs))
        }
        Text(
            text = label,
            style = MeroType.Caption.copy(fontWeight = FontWeight.Medium, color = fg),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MeroTopBar(
    title: String,
    modifier: Modifier = Modifier,
    showLogo: Boolean = false,
    leadingAction: (@Composable () -> Unit)? = null,
    trailingActions: @Composable RowScope.() -> Unit = {}
) {
    val colors = LocalMeroColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = MeroSpacing.lg)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
            modifier = Modifier.weight(1f)
        ) {
            if (leadingAction != null) {
                leadingAction()
            } else if (showLogo) {
                MeroLotusEmblem(size = 28.dp, tint = colors.primary)
            }
            Text(
                text = title,
                style = MeroType.Title.copy(color = if (showLogo) colors.primary else colors.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
            content = trailingActions
        )
    }
}

enum class MeroTab(val route: String) {
    HOME("home"),
    LIKES("likes"),
    EXPLORE("explore"),
    CULTURE("culture"),
    PROFILE("profile")
}

@Composable
fun MeroBottomNav(
    currentTab: MeroTab,
    onSelectTab: (MeroTab) -> Unit,
    labels: Map<MeroTab, String>,
    pendingCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = LocalMeroColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.sm)
    ) {
        MeroSurfacePanel(
            cornerRadius = MeroRadius.pill,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(60.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = MeroSpacing.sm)
            ) {
                BottomNavItem(
                    label = labels[MeroTab.HOME] ?: "Home",
                    icon = if (currentTab == MeroTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                    selected = currentTab == MeroTab.HOME,
                    onClick = { onSelectTab(MeroTab.HOME) },
                    testTag = "nav_home",
                    modifier = Modifier.weight(1f)
                )
                BottomNavItem(
                    label = labels[MeroTab.LIKES] ?: "Likes",
                    icon = if (currentTab == MeroTab.LIKES) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    selected = currentTab == MeroTab.LIKES,
                    badge = pendingCount,
                    onClick = { onSelectTab(MeroTab.LIKES) },
                    testTag = "nav_likes",
                    modifier = Modifier.weight(1f)
                )

                // Center distinctive circular action (Lotus / Discovery & Culture quick lens)
                val lotusInteraction = remember { MutableInteractionSource() }
                val lotusSelected = currentTab == MeroTab.EXPLORE
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .meroBouncyPress(interactionSource = lotusInteraction, enabled = true, pressedScale = 0.90f)
                        .meroMicroWiggle(trigger = lotusSelected, enabled = lotusSelected, maxAngleDeg = 7f)
                        .clip(CircleShape)
                        .background(colors.primary)
                        .clickable(
                            interactionSource = lotusInteraction,
                            indication = androidx.compose.foundation.LocalIndication.current
                        ) { onSelectTab(MeroTab.EXPLORE) }
                        .testTag("nav_center_lotus")
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFlorist,
                        contentDescription = labels[MeroTab.EXPLORE] ?: "Explore",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                BottomNavItem(
                    label = labels[MeroTab.CULTURE] ?: "Culture",
                    icon = if (currentTab == MeroTab.CULTURE) Icons.Filled.Spa else Icons.Outlined.Spa,
                    selected = currentTab == MeroTab.CULTURE,
                    onClick = { onSelectTab(MeroTab.CULTURE) },
                    testTag = "nav_culture",
                    modifier = Modifier.weight(1f)
                )
                BottomNavItem(
                    label = labels[MeroTab.PROFILE] ?: "Profile",
                    icon = if (currentTab == MeroTab.PROFILE) Icons.Filled.Person else Icons.Outlined.Person,
                    selected = currentTab == MeroTab.PROFILE,
                    onClick = { onSelectTab(MeroTab.PROFILE) },
                    testTag = "nav_profile",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    badge: Int = 0
) {
    val colors = LocalMeroColors.current
    val motion = LocalMeroMotionConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val fg by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.textMuted,
        animationSpec = motion.smoothTween(),
        label = "nav_fg"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected && !motion.reducedMotion) 1.1f else 1f,
        animationSpec = motion.bouncySpring(dampingRatio = 0.50f),
        label = "nav_icon_scale"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 48.dp)
            .meroBouncyPress(interactionSource = interactionSource, enabled = true, pressedScale = 0.92f)
            .clip(RoundedCornerShape(MeroRadius.small))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
            .padding(vertical = MeroSpacing.xs)
            .testTag(testTag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
                    .meroMicroWiggle(trigger = selected, enabled = selected, maxAngleDeg = 5f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = fg,
                    modifier = Modifier.size(24.dp)
                )
                if (badge > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(colors.primary)
                    )
                }
            }
            Text(
                text = label,
                style = MeroType.Caption.copy(
                    color = fg,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MeroLotusEmblem(size: Dp, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val center = Path().apply {
            moveTo(w * 0.5f, h * 0.12f)
            cubicTo(w * 0.68f, h * 0.35f, w * 0.68f, h * 0.72f, w * 0.5f, h * 0.88f)
            cubicTo(w * 0.32f, h * 0.72f, w * 0.32f, h * 0.35f, w * 0.5f, h * 0.12f)
            close()
        }
        val left = Path().apply {
            moveTo(w * 0.5f, h * 0.86f)
            cubicTo(w * 0.18f, h * 0.78f, w * 0.08f, h * 0.45f, w * 0.22f, h * 0.28f)
            cubicTo(w * 0.38f, h * 0.42f, w * 0.44f, h * 0.64f, w * 0.5f, h * 0.86f)
            close()
        }
        val right = Path().apply {
            moveTo(w * 0.5f, h * 0.86f)
            cubicTo(w * 0.82f, h * 0.78f, w * 0.92f, h * 0.45f, w * 0.78f, h * 0.28f)
            cubicTo(w * 0.62f, h * 0.42f, w * 0.56f, h * 0.64f, w * 0.5f, h * 0.86f)
            close()
        }
        drawPath(left, tint)
        drawPath(right, tint)
        drawPath(center, tint)
        drawCircle(tint, radius = w * 0.06f, center = Offset(w * 0.5f, h * 0.08f))
    }
}

private fun extractInitials(rawName: String): String {
    val parts = rawName.trim()
        .substringBefore(",")
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "मे"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> (parts[0].take(1) + parts.last().take(1)).uppercase()
    }
}

@Composable
fun MeroAvatarImage(
    photoData: String?,
    displayName: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalMeroColors.current
    val bitmap = remember(photoData) {
        if (photoData.isNullOrBlank()) null
        else runCatching {
            val clean = photoData.substringAfter("base64,", photoData)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }
    val initials = remember(displayName) { extractInitials(displayName) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.surface2)
            .border(2.dp, colors.border, CircleShape)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            MeroLotusEmblem(
                size = size * 0.68f,
                tint = colors.border
            )
            Text(
                text = initials,
                style = if (size >= 80.dp) {
                    MeroType.Title.copy(color = colors.primary, fontWeight = FontWeight.Bold)
                } else {
                    MeroType.Heading.copy(color = colors.primary, fontWeight = FontWeight.Bold)
                },
                maxLines = 1
            )
        }
    }
}

@Composable
fun MeroPhotoBox(
    photoData: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    preserveAspectRatio: Boolean = false
) {
    val colors = LocalMeroColors.current
    val decoded = remember(photoData) {
        if (photoData.isNullOrBlank()) null
        else if (photoData.startsWith("http://") || photoData.startsWith("https://")) null
        else MediaHelper.decodeDataUriBitmap(photoData)
    }
    var remoteBitmap by remember(photoData) { mutableStateOf<android.graphics.Bitmap?>(null) }
    var isLoadingRemote by remember(photoData) {
        mutableStateOf(photoData != null && (photoData.startsWith("http://") || photoData.startsWith("https://")))
    }
    if (photoData != null && (photoData.startsWith("http://") || photoData.startsWith("https://"))) {
        LaunchedEffect(photoData) {
            isLoadingRemote = true
            val bytes = MeroStorageMediaManager.downloadRemoteImageBytes(photoData)
            remoteBitmap = bytes?.let { MediaHelper.decodeUprightBitmap(it) }
            isLoadingRemote = false
        }
    }

    val bitmap = decoded ?: remoteBitmap
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }
    val initials = remember(contentDescription) { extractInitials(contentDescription) }

    val containerModifier = if (preserveAspectRatio && bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
        val ratio = MediaFormatters.computeDisplayAspectRatio(bitmap.width, bitmap.height) ?: 1f
        modifier.aspectRatio(ratio)
    } else {
        modifier
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = containerModifier.background(colors.surface2)
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = contentDescription,
                contentScale = if (preserveAspectRatio) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (isLoadingRemote) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = colors.primary,
                strokeWidth = 2.5.dp
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                modifier = Modifier.padding(MeroSpacing.lg)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(2.dp, colors.primary, CircleShape)
                ) {
                    MeroLotusEmblem(
                        size = 56.dp,
                        tint = colors.border
                    )
                    Text(
                        text = initials,
                        style = MeroType.Title.copy(color = colors.primary, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

/**
 * Sharp, aspect-ratio-preserving preview for shared chat photos, video thumbnails, and feed media.
 * Supports base64 data URIs, local cache files, and Firebase Storage HTTPS URLs without forced
 * square cropping or stretching.
 */
@Composable
fun MeroMediaPreviewImage(
    messageId: String = "",
    mediaData: String = "",
    mediaUrl: String = "",
    thumbnailData: String = "",
    thumbnailUrl: String = "",
    naturalWidth: Int = 0,
    naturalHeight: Int = 0,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalMeroColors.current

    val inlineSeed = remember(thumbnailData, mediaData) {
        when {
            mediaData.isNotBlank() && !mediaData.startsWith("data:video") -> mediaData
            thumbnailData.isNotBlank() -> thumbnailData
            else -> ""
        }
    }
    var loadedBitmap by remember(messageId, inlineSeed) {
        mutableStateOf(inlineSeed.takeIf { it.isNotBlank() }?.let { MediaHelper.decodeDataUriBitmap(it) })
    }
    val rawRemote = thumbnailUrl.ifBlank {
        if (mediaUrl.isNotBlank() && !mediaData.startsWith("data:video")) mediaUrl else ""
    }
    val remoteTarget = rawRemote.takeIf { it.startsWith("http://") || it.startsWith("https://") }.orEmpty()
    var isLoading by remember(messageId, remoteTarget) {
        mutableStateOf(loadedBitmap == null && (remoteTarget.isNotBlank() || messageId.isNotBlank()))
    }
    var loadFailed by remember(messageId, remoteTarget) { mutableStateOf(false) }

    if (loadedBitmap == null && (remoteTarget.isNotBlank() || messageId.isNotBlank())) {
        LaunchedEffect(messageId, remoteTarget) {
            isLoading = loadedBitmap == null
            loadFailed = false
            val thumbCacheFile = if (messageId.isNotBlank()) {
                File(MeroStorageMediaManager.cacheDir(context), "${messageId}_thumb.jpg")
            } else null

            val thumbBytes = thumbCacheFile?.takeIf { it.exists() && it.length() > 0L }?.readBytes()
            if (thumbBytes != null) {
                MediaHelper.decodeUprightBitmap(thumbBytes)?.let { loadedBitmap = it }
                isLoading = false
                if (loadedBitmap != null) return@LaunchedEffect
            }

            if (messageId.isNotBlank()) {
                val cachedMedia = MeroStorageMediaManager.findCachedMediaFile(context, messageId)
                if (cachedMedia != null && !cachedMedia.name.endsWith(".mp4") && !cachedMedia.name.endsWith(".m4a")) {
                    val bmp = runCatching { MediaHelper.decodeUprightBitmap(cachedMedia.readBytes()) }.getOrNull()
                    if (bmp != null) {
                        loadedBitmap = bmp
                        isLoading = false
                        return@LaunchedEffect
                    }
                }
            }

            if (remoteTarget.isNotBlank()) {
                val remoteBytes = MeroStorageMediaManager.downloadRemoteImageBytes(remoteTarget)
                if (remoteBytes != null && remoteBytes.isNotEmpty()) {
                    thumbCacheFile?.let { runCatching { it.writeBytes(remoteBytes) } }
                    val bmp = MediaHelper.decodeUprightBitmap(remoteBytes)
                    if (bmp != null) {
                        loadedBitmap = bmp
                    } else {
                        loadFailed = loadedBitmap == null
                    }
                } else {
                    loadFailed = loadedBitmap == null
                }
            }
            isLoading = false
        }
    }

    val effW = naturalWidth.takeIf { it > 0 } ?: (loadedBitmap?.width ?: 0)
    val effH = naturalHeight.takeIf { it > 0 } ?: (loadedBitmap?.height ?: 0)
    val computedRatio = MediaFormatters.computeDisplayAspectRatio(effW, effH) ?: (4f / 3f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp, max = 380.dp)
            .aspectRatio(computedRatio, matchHeightConstraintsFirst = computedRatio < 1f)
            .background(colors.surface2)
    ) {
        val bmp = loadedBitmap
        if (bmp != null) {
            Image(
                bitmap = remember(bmp) { bmp.asImageBitmap() },
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = colors.primary,
                strokeWidth = 2.5.dp
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                modifier = Modifier.padding(MeroSpacing.md)
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(24.dp)
                )
                if (loadFailed) {
                    Text(
                        text = "Preview unavailable",
                        style = MeroType.Caption.copy(color = colors.textMuted)
                    )
                }
            }
        }
    }
}

/**
 * Renders custom gallery stickers (PNG, WEBP, GIF) transparently without opaque frames,
 * preserving alpha channels, original aspect ratio, and animated playback when supported.
 */
@Composable
fun MeroStickerImage(
    message: ChatMessage,
    conversationId: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalMeroColors.current

    var stickerFile by remember(message.id, message.mediaUrl) { mutableStateOf<File?>(null) }
    var stickerBitmap by remember(message.id, message.mediaData) {
        mutableStateOf(
            if (message.mediaData.isNotBlank()) MediaHelper.decodeDataUriBitmap(message.mediaData)
            else null
        )
    }
    var isLoading by remember(message.id) {
        mutableStateOf(stickerBitmap == null && message.mediaData.isBlank())
    }

    LaunchedEffect(message.id, message.mediaUrl, message.mediaChunkCount) {
        val cached = MeroStorageMediaManager.findCachedMediaFile(context, message.id)
        if (cached != null && cached.exists() && cached.length() > 0L) {
            stickerFile = cached
            if (stickerBitmap == null) {
                stickerBitmap = runCatching { BitmapFactory.decodeFile(cached.absolutePath) }.getOrNull()
            }
            isLoading = false
            return@LaunchedEffect
        }

        if (message.mediaData.isNotBlank()) {
            val cleanB64 = message.mediaData.substringAfter("base64,", message.mediaData)
            val bytes = runCatching { Base64.decode(cleanB64, Base64.DEFAULT) }.getOrNull()
            if (bytes != null && bytes.isNotEmpty()) {
                val ext = MediaFormatters.extensionForMime(message.mediaMimeType, "png")
                val out = File(MeroStorageMediaManager.cacheDir(context), "${message.id}_media.$ext")
                runCatching {
                    out.parentFile?.mkdirs()
                    out.writeBytes(bytes)
                    stickerFile = out
                }
                if (stickerBitmap == null) {
                    stickerBitmap = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
                }
                isLoading = false
                return@LaunchedEffect
            }
        }

        isLoading = true
        val resolved = MeroStorageMediaManager.resolvePlayableLocalFile(
            context = context,
            message = message,
            conversationIdHint = conversationId
        ).getOrNull()
        if (resolved != null && resolved.exists() && resolved.length() > 0L) {
            stickerFile = resolved
            if (stickerBitmap == null) {
                stickerBitmap = runCatching { BitmapFactory.decodeFile(resolved.absolutePath) }.getOrNull()
            }
        }
        isLoading = false
    }

    val isPotentiallyAnimated = remember(message.mediaMimeType, stickerFile?.name) {
        val mime = message.mediaMimeType.lowercase()
        val ext = stickerFile?.extension?.lowercase().orEmpty()
        mime == "image/gif" || mime == "image/webp" || ext == "gif" || ext == "webp"
    }

    val effW = message.mediaWidth.takeIf { it > 0 } ?: (stickerBitmap?.width ?: 180)
    val effH = message.mediaHeight.takeIf { it > 0 } ?: (stickerBitmap?.height ?: 180)
    val ratio = MediaFormatters.computeDisplayAspectRatio(effW, effH, minRatio = 0.45f, maxRatio = 2.2f) ?: 1f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .widthIn(min = 96.dp, max = 188.dp)
            .heightIn(min = 96.dp, max = 188.dp)
            .aspectRatio(ratio, matchHeightConstraintsFirst = ratio < 1f)
    ) {
        val file = stickerFile
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && isPotentiallyAnimated && file != null && file.exists()) {
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { ctx ->
                    android.widget.ImageView(ctx).apply {
                        scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                        adjustViewBounds = true
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    }
                },
                update = { imageView ->
                    imageView.contentDescription = contentDescription
                    val decodedDrawable = runCatching {
                        val src = android.graphics.ImageDecoder.createSource(file)
                        android.graphics.ImageDecoder.decodeDrawable(src)
                    }.getOrNull()
                    if (decodedDrawable != null) {
                        imageView.setImageDrawable(decodedDrawable)
                        if (decodedDrawable is android.graphics.drawable.AnimatedImageDrawable) {
                            decodedDrawable.repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE
                            decodedDrawable.start()
                        }
                    } else if (stickerBitmap != null) {
                        imageView.setImageBitmap(stickerBitmap)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val bmp = stickerBitmap
            if (bmp != null) {
                Image(
                    bitmap = remember(bmp) { bmp.asImageBitmap() },
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = colors.primary,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = contentDescription,
                    tint = colors.textMuted,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
fun MeroBannerImage(
    bannerData: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier
) {
    val colors = LocalMeroColors.current
    val preset = ProfileBannerPreset.fromId(bannerData)
    val customBitmap = remember(bannerData) {
        if (bannerData.isNullOrBlank() || preset != null || bannerData.startsWith("preset:")) null
        else runCatching {
            val clean = bannerData.substringAfter("base64,", bannerData)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }

    Box(modifier = modifier) {
        when {
            customBitmap != null -> {
                Image(
                    bitmap = customBitmap,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            preset?.drawableRes != null -> {
                Image(
                    painter = painterResource(id = preset.drawableRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            preset == ProfileBannerPreset.THEME_SILK -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(colors.primary, colors.surface2)
                            )
                        )
                )
            }
            else -> {
                Image(
                    painter = painterResource(id = com.example.R.drawable.img_profile_cover_dusk),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun MeroLoadingState(
    message: String = "",
    modifier: Modifier = Modifier
) {
    val colors = LocalMeroColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(MeroSpacing.xxl)
    ) {
        CircularProgressIndicator(color = colors.primary)
        if (message.isNotBlank()) {
            Spacer(Modifier.height(MeroSpacing.md))
            Text(
                text = message,
                style = MeroType.Body.copy(color = colors.textMuted),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun MeroEmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalMeroColors.current
    MeroCard(modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MeroSpacing.md),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = MeroSpacing.lg)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.surface2)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = title,
                style = MeroType.Heading.copy(color = colors.text),
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MeroType.Body.copy(color = colors.textMuted),
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                MeroSecondaryButton(
                    text = actionLabel,
                    onClick = onAction,
                    testTag = "empty_state_action"
                )
            }
        }
    }
}

@Composable
fun MeroErrorState(
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMeroColors.current
    MeroCard(modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MeroSpacing.md),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = colors.danger,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = message,
                style = MeroType.Body.copy(color = colors.text),
                textAlign = TextAlign.Center
            )
            MeroSecondaryButton(
                text = retryLabel,
                onClick = onRetry,
                testTag = "error_retry_button"
            )
        }
    }
}

@Composable
fun MeroToast(
    message: String?,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalMeroColors.current
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(MeroRadius.pill),
            color = colors.text,
            shadowElevation = 6.dp,
            modifier = Modifier.padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.sm)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.md),
                modifier = Modifier.padding(horizontal = MeroSpacing.lg, vertical = MeroSpacing.md)
            ) {
                Text(
                    text = message.orEmpty(),
                    style = MeroType.Body.copy(color = colors.bg),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (actionLabel != null && onAction != null) {
                    Text(
                        text = actionLabel,
                        style = MeroType.Body.copy(
                            color = colors.primary,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onAction)
                            .padding(horizontal = MeroSpacing.xs)
                    )
                }
            }
        }
    }
}

@Composable
fun MeroPresenceDot(
    isOnline: Boolean,
    size: Dp = 10.dp,
    borderColor: Color = LocalMeroColors.current.surface,
    modifier: Modifier = Modifier
) {
    val colors = LocalMeroColors.current
    val dotColor by animateColorAsState(
        targetValue = if (isOnline) colors.success else colors.textMuted,
        animationSpec = tween(200),
        label = "presence_dot"
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(dotColor)
            .border(1.5.dp, borderColor, CircleShape)
    )
}

@Composable
fun MeroPresenceBadge(
    isOnline: Boolean,
    label: String,
    onDarkBackground: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalMeroColors.current
    val pillBg = when {
        onDarkBackground -> Color(0xFF1A0C13)
        else -> colors.surface2
    }
    val textColor = when {
        onDarkBackground -> Color.White
        isOnline -> colors.success
        else -> colors.textMuted
    }
    val pillBorder = when {
        onDarkBackground -> BorderStroke(1.dp, Color(0xFF4B283A))
        isOnline -> BorderStroke(1.dp, colors.success)
        else -> BorderStroke(1.dp, colors.border)
    }
    Surface(
        shape = RoundedCornerShape(MeroRadius.pill),
        color = pillBg,
        border = pillBorder,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
            modifier = Modifier.padding(horizontal = MeroSpacing.sm, vertical = MeroSpacing.xs)
        ) {
            MeroPresenceDot(
                isOnline = isOnline,
                size = 8.dp,
                borderColor = if (onDarkBackground) Color.White else colors.surface
            )
            Text(
                text = label,
                style = MeroType.Caption.copy(
                    color = textColor,
                    fontWeight = if (isOnline) FontWeight.Bold else FontWeight.Normal
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Interactive preview card rendered inside Settings -> Appearance so users see
 * the genuine tactile look of Neumorphism, Glassmorphism, or Creamy Aesthetic before switching.
 */
@Composable
fun MeroUiStylePreviewCard(
    uiStyle: MeroUiStyle,
    themeCatalog: MeroThemeCatalog,
    isDark: Boolean,
    isSelected: Boolean,
    title: String,
    subtitle: String,
    badgeLabel: String,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "settings_ui_style_${uiStyle.id}"
) {
    val activeColors = LocalMeroColors.current
    val previewColors = remember(themeCatalog, isDark, uiStyle) {
        tokensFor(catalog = themeCatalog, dark = isDark, uiStyle = uiStyle)
    }

    MeroSurfacePanel(
        cornerRadius = MeroRadius.card,
        borderColor = if (isSelected) activeColors.primary else activeColors.border,
        onClick = onSelect,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isSelected) {
                    Modifier.border(2.dp, activeColors.primary, RoundedCornerShape(MeroRadius.card))
                } else {
                    Modifier
                }
            )
            .testTag(testTag)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(MeroSpacing.md),
            modifier = Modifier
                .fillMaxWidth()
                .padding(MeroSpacing.md)
        ) {
            // Live miniature preview canvas in the target UI style
            CompositionLocalProvider(
                LocalMeroColors provides previewColors,
                LocalMeroUiStyle provides uiStyle
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(MeroRadius.small))
                        .border(1.dp, previewColors.border, RoundedCornerShape(MeroRadius.small))
                ) {
                    MeroScreenBackground {
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(MeroSpacing.sm)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                MeroSurfacePanel(
                                    cornerRadius = MeroRadius.small,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = MeroSpacing.sm)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(previewColors.primary)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(MeroRadius.pill))
                                                .background(previewColors.textMuted.copy(alpha = 0.35f))
                                        )
                                    }
                                }
                                Spacer(Modifier.width(MeroSpacing.sm))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(MeroRadius.pill))
                                        .background(previewColors.primary)
                                        .padding(horizontal = MeroSpacing.sm)
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        style = MeroType.Caption.copy(
                                            color = previewColors.onPrimary,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                MeroSurfacePanel(
                                    cornerRadius = MeroRadius.pill,
                                    isInset = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(24.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.CenterStart,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = MeroSpacing.sm)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.55f)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(MeroRadius.pill))
                                                .background(previewColors.textMuted.copy(alpha = 0.4f))
                                        )
                                    }
                                }
                                MeroSurfacePanel(
                                    cornerRadius = MeroRadius.pill,
                                    fillColor = previewColors.primary,
                                    borderColor = Color.Transparent,
                                    modifier = Modifier
                                        .width(56.dp)
                                        .height(24.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize())
                                }
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MeroType.Body.copy(
                            color = if (isSelected) activeColors.primary else activeColors.text,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MeroType.Caption.copy(color = activeColors.textMuted),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) activeColors.primary else activeColors.surface2)
                        .border(
                            1.dp,
                            if (isSelected) activeColors.primary else activeColors.border,
                            CircleShape
                        )
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = title,
                            tint = activeColors.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

