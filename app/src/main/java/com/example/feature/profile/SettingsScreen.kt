package com.example.feature.profile

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.compose.ui.platform.testTag
import com.example.core.audio.MeroRingtoneCatalog
import com.example.core.audio.MeroSoundAndHapticHelper
import com.example.core.data.LocalAppPreferences
import com.example.core.designsystem.LocalMeroColors
import com.example.core.designsystem.MeroButton
import com.example.core.designsystem.MeroCard
import com.example.core.designsystem.MeroChip
import com.example.core.designsystem.MeroFontCatalog
import com.example.core.designsystem.MeroIconButton
import com.example.core.designsystem.MeroInput
import com.example.core.designsystem.MeroListItem
import com.example.core.designsystem.MeroRadius
import com.example.core.designsystem.MeroScreenBackground
import com.example.core.designsystem.MeroSecondaryButton
import com.example.core.designsystem.MeroSpacing
import com.example.core.designsystem.MeroSurfacePanel
import com.example.core.designsystem.MeroThemeCatalog
import com.example.core.designsystem.MeroThemeMode
import com.example.core.designsystem.MeroTopBar
import com.example.core.designsystem.MeroType
import com.example.core.designsystem.MeroUiStyle
import com.example.core.designsystem.MeroUiStylePreviewCard
import com.example.core.designsystem.tokensFor
import com.example.core.domain.BlockRecord
import com.example.core.domain.PrivateUser
import com.example.core.localization.AppLanguage
import com.example.core.localization.AppStrings
import com.example.core.media.CustomDurationUnit
import com.example.core.media.DisappearingMediaPresets
import com.example.core.notifications.MeroNotificationHelper
import com.example.core.security.BiometricLockHelper
import androidx.compose.material.icons.filled.Refresh
import com.example.BuildConfig
import com.example.core.update.GitHubReleaseInfo
import com.example.core.update.GitHubUpdateManager
import com.example.core.util.DataExportHelper
import com.example.core.util.DisplayRefreshInfo
import com.example.core.util.ExportFormat
import com.example.core.util.ExportUserData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    language: AppLanguage,
    localPrefs: LocalAppPreferences,
    privateUser: PrivateUser?,
    blockedUsers: List<BlockRecord>,
    buildExportData: () -> ExportUserData,
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeCatalog: (MeroThemeCatalog) -> Unit,
    onSelectFontCatalog: (MeroFontCatalog) -> Unit,
    onSelectThemeMode: (MeroThemeMode) -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onToggleBoolean: (String, Boolean) -> Unit,
    onToggleVisibility: (Boolean) -> Unit,
    onUnblockUser: (String) -> Unit,
    onExportSuccessToast: (String) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    onToggleOnlineStatus: (Boolean) -> Unit = {},
    onToggleHaptics: (Boolean) -> Unit = {},
    onToggleDailyReminders: (Boolean) -> Unit = {},
    onSelectRingtone: (channel: String, id: String, customUri: String?) -> Unit = { _, _, _ -> },
    onSelectDisappearingMediaDuration: (Long) -> Unit = {},
    isCheckingUpdate: Boolean = false,
    latestReleaseInfo: GitHubReleaseInfo? = null,
    onToggleAutoUpdateCheck: (Boolean) -> Unit = {},
    onCheckGithubUpdates: () -> Unit = {},
    onDownloadLatestFromGithub: (String) -> Unit = {},
    onOpenDisclaimerWhatsNew: () -> Unit = {},
    onOpenCustomReminders: () -> Unit = {},
    onToggleAutoAcceptInterests: (Boolean) -> Unit = {},
    onUpdateCallAutoApprove: (enabled: Boolean?, delaySec: Int?) -> Unit = { _, _ -> },
    hasFixedMatch: Boolean = false,
    fixedMatchPartnerName: String = "",
    onToggleFixedMatch: (Boolean) -> Unit = {},
    onOpenActiveMatchChat: () -> Unit = {},
    onSelectUiStyle: (MeroUiStyle) -> Unit = {},
    onImportHomepageWallpaper: (android.net.Uri) -> Unit = {},
    onRemoveHomepageWallpaper: () -> Unit = {},
    refreshRateInfo: DisplayRefreshInfo = DisplayRefreshInfo(),
    onToggleAutoHighRefreshRate: (Boolean) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val colors = LocalMeroColors.current
    val dialogContainerColor = if (localPrefs.uiStyle == MeroUiStyle.GLASSMORPHISM) {
        colors.surface.copy(alpha = 0.94f)
    } else {
        colors.surface
    }
    val s = AppStrings.forLanguage(language)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isNe = language == AppLanguage.NEPALI
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showDisappearingDialog by remember { mutableStateOf(false) }
    var permissionRefreshKey by remember { mutableIntStateOf(0) }

    fun saveExportToUri(uri: android.net.Uri?, format: ExportFormat) {
        if (uri == null) return
        scope.launch {
            val data = buildExportData()
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        DataExportHelper.writeToStream(format, data, out)
                    } ?: error("OutputStream unavailable")
                    true
                }.getOrDefault(false)
            }
            onExportSuccessToast(
                if (ok) {
                    if (isNe) "तपाईंको डेटा (${format.extension.uppercase()}) निर्यात गरियो।"
                    else "Your ${format.extension.uppercase()} export is saved!"
                } else {
                    if (isNe) "फाइल सुरक्षित गर्न सकिएन।"
                    else "Could not write export file."
                }
            )
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.PDF.mimeType)
    ) { uri -> saveExportToUri(uri, ExportFormat.PDF) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.CSV.mimeType)
    ) { uri -> saveExportToUri(uri, ExportFormat.CSV) }

    val txtExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.TXT.mimeType)
    ) { uri -> saveExportToUri(uri, ExportFormat.TXT) }

    val jsonExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.JSON.mimeType)
    ) { uri -> saveExportToUri(uri, ExportFormat.JSON) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionRefreshKey += 1
        onToggleBoolean("notificationsEnabled", granted)
    }

    val reminderPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionRefreshKey += 1
        onToggleDailyReminders(granted)
    }

    var pendingCustomChannel by remember { mutableStateOf("call") }
    val customAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val channel = pendingCustomChannel
            scope.launch {
                val res = MeroSoundAndHapticHelper.copyCustomRingtone(context, channel, uri)
                res.onSuccess { localFileUri ->
                    onSelectRingtone(channel, MeroRingtoneCatalog.ID_CUSTOM, localFileUri)
                    MeroSoundAndHapticHelper.playOneShotTone(
                        context = context,
                        channel = channel,
                        ringtoneId = MeroRingtoneCatalog.ID_CUSTOM,
                        customUriString = localFileUri
                    )
                    onExportSuccessToast(
                        if (isNe) "आफ्नै रिङटोन सुरक्षित र लागू गरियो!" else "Custom ringtone saved!"
                    )
                }.onFailure { err ->
                    onExportSuccessToast(err.localizedMessage ?: "Audio file error.")
                }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { permissionRefreshKey += 1 }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { permissionRefreshKey += 1 }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { permissionRefreshKey += 1 }

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onImportHomepageWallpaper(uri)
    }

    val legacyWallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onImportHomepageWallpaper(uri)
    }

    MeroScreenBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            MeroTopBar(
                title = s.settings,
                leadingAction = {
                    MeroIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = s.back,
                        onClick = onBack,
                        testTag = "settings_back_button"
                    )
                }
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(MeroSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(MeroSpacing.lg)
            ) {
                // Global Appearance & UI Style Switcher (Neumorphism, Glassmorphism, Creamy Aesthetic)
                MeroCard(modifier = Modifier.testTag("settings_appearance_card")) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = s.appearanceSectionTitle,
                            style = MeroType.Heading.copy(color = colors.text)
                        )
                    }
                    Text(
                        text = s.appearanceSectionSubtitle,
                        style = MeroType.Caption.copy(color = colors.textMuted)
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(MeroSpacing.md),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MeroUiStyle.entries.forEach { uiStyle ->
                            val isSelected = localPrefs.uiStyle == uiStyle
                            MeroUiStylePreviewCard(
                                uiStyle = uiStyle,
                                themeCatalog = localPrefs.themeCatalog,
                                isDark = colors.isDark,
                                isSelected = isSelected,
                                title = if (isNe) uiStyle.labelNe else uiStyle.labelEn,
                                subtitle = if (isNe) uiStyle.subtitleNe else uiStyle.subtitleEn,
                                badgeLabel = if (isSelected) s.uiStyleActiveBadge else uiStyle.labelEn.substringBefore(" "),
                                onSelect = {
                                    MeroSoundAndHapticHelper.triggerHaptic(
                                        context,
                                        enabled = localPrefs.hapticFeedbackEnabled
                                    )
                                    onSelectUiStyle(uiStyle)
                                },
                                testTag = "settings_ui_style_${uiStyle.id}"
                            )
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    // Custom Homepage Wallpaper (Portrait Only)
                    val wallpaperPath = localPrefs.homepageWallpaperPath
                    val wallpaperThumb by produceState<android.graphics.Bitmap?>(
                        initialValue = null,
                        key1 = wallpaperPath
                    ) {
                        value = if (wallpaperPath.isNotBlank()) {
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    val f = File(wallpaperPath)
                                    if (!f.exists() || f.length() <= 0L) return@runCatching null
                                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                    BitmapFactory.decodeFile(f.absolutePath, bounds)
                                    val sample = ((bounds.outHeight.coerceAtLeast(1)) / 420).coerceAtLeast(1)
                                    BitmapFactory.decodeFile(
                                        f.absolutePath,
                                        BitmapFactory.Options().apply { inSampleSize = sample }
                                    )
                                }.getOrNull()
                            }
                        } else null
                    }
                    val hasWallpaper = wallpaperPath.isNotBlank() && File(wallpaperPath).exists()

                    Column(
                        verticalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Image,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = s.homepageWallpaperTitle,
                                style = MeroType.Heading.copy(color = colors.text),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = s.homepageWallpaperSubtitle,
                            style = MeroType.Caption.copy(color = colors.textMuted)
                        )
                        if (hasWallpaper) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.md),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(MeroRadius.small))
                                    .background(colors.surface2)
                                    .border(1.dp, colors.border, RoundedCornerShape(MeroRadius.small))
                                    .padding(MeroSpacing.sm)
                                    .testTag("settings_wallpaper_preview")
                            ) {
                                val bmp = wallpaperThumb
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .width(72.dp)
                                        .aspectRatio(9f / 16f)
                                        .clip(RoundedCornerShape(MeroRadius.small))
                                        .background(colors.bg)
                                        .border(1.dp, colors.border, RoundedCornerShape(MeroRadius.small))
                                ) {
                                    if (bmp != null) {
                                        Image(
                                            bitmap = remember(bmp) { bmp.asImageBitmap() },
                                            contentDescription = s.homepageWallpaperTitle,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Image,
                                            contentDescription = null,
                                            tint = colors.primary
                                        )
                                    }
                                }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    MeroSecondaryButton(
                                        text = s.changeWallpaper,
                                        leadingIcon = Icons.Filled.Image,
                                        onClick = {
                                            runCatching {
                                                wallpaperPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }.onFailure {
                                                legacyWallpaperPickerLauncher.launch("image/*")
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "settings_wallpaper_import_button"
                                    )
                                    MeroSecondaryButton(
                                        text = s.removeWallpaper,
                                        leadingIcon = Icons.Filled.Delete,
                                        isDanger = true,
                                        onClick = onRemoveHomepageWallpaper,
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "settings_wallpaper_remove_button"
                                    )
                                }
                            }
                        } else {
                            MeroButton(
                                text = s.importWallpaperFromGallery,
                                leadingIcon = Icons.Filled.Image,
                                onClick = {
                                    runCatching {
                                        wallpaperPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }.onFailure {
                                        legacyWallpaperPickerLauncher.launch("image/*")
                                    }
                                },
                                testTag = "settings_wallpaper_import_button"
                            )
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    // Automatic High Refresh Rate Support (60Hz / 90Hz / 120Hz+)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable {
                                    MeroSoundAndHapticHelper.triggerHaptic(
                                        context,
                                        enabled = localPrefs.hapticFeedbackEnabled
                                    )
                                    onToggleAutoHighRefreshRate(!localPrefs.autoHighRefreshRate)
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                                modifier = Modifier.weight(1f).padding(end = MeroSpacing.md)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Speed,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = s.highRefreshRateToggle,
                                    style = MeroType.Body.copy(color = colors.text, fontWeight = FontWeight.Medium)
                                )
                            }
                            Switch(
                                checked = localPrefs.autoHighRefreshRate,
                                onCheckedChange = { enabled ->
                                    MeroSoundAndHapticHelper.triggerHaptic(
                                        context,
                                        enabled = localPrefs.hapticFeedbackEnabled
                                    )
                                    onToggleAutoHighRefreshRate(enabled)
                                },
                                modifier = Modifier.testTag("settings_high_refresh_switch")
                            )
                        }
                        Text(
                            text = "${s.highRefreshRateSubtitle} (${refreshRateInfo.activeHzInt}Hz · ${refreshRateInfo.supportedRatesSummary})",
                            style = MeroType.Caption.copy(color = colors.textMuted)
                        )
                        if (refreshRateInfo.isPowerSaveMode) {
                            Text(
                                text = s.highRefreshRateBatterySaverNote,
                                style = MeroType.Caption.copy(color = colors.primary, fontWeight = FontWeight.Medium)
                            )
                        }
                    }
                }

                // Themes, Fonts & Language
                MeroCard {
                    Text(text = s.languageLabel, style = MeroType.Heading.copy(color = colors.text))
                    Row(horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                        AppLanguage.entries.forEach { lang ->
                            MeroChip(
                                label = lang.label,
                                selected = language == lang,
                                onClick = { onSelectLanguage(lang) },
                                modifier = Modifier.weight(1f),
                                testTag = "settings_lang_${lang.code}"
                            )
                        }
                    }

                    Text(text = s.themeCatalogLabel, style = MeroType.Heading.copy(color = colors.text))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
                    ) {
                        MeroThemeCatalog.entries.forEach { cat ->
                            val selected = localPrefs.themeCatalog == cat
                            val previewPrimary = tokensFor(cat, dark = colors.isDark, uiStyle = localPrefs.uiStyle).primary
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(MeroRadius.pill))
                                .background(if (selected) colors.primary else colors.surface2)
                                .border(
                                    1.dp,
                                    if (selected) colors.primary else colors.border,
                                    RoundedCornerShape(MeroRadius.pill)
                                )
                                .clickable { onSelectThemeCatalog(cat) }
                                .padding(horizontal = MeroSpacing.md, vertical = MeroSpacing.sm)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) colors.onPrimary else previewPrimary)
                            )
                            Spacer(Modifier.width(MeroSpacing.xs))
                            Text(
                                text = if (isNe) cat.labelNe else cat.labelEn,
                                style = MeroType.Caption.copy(
                                    color = if (selected) colors.onPrimary else colors.text,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                Text(text = s.fontCatalogLabel, style = MeroType.Heading.copy(color = colors.text))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
                ) {
                    MeroFontCatalog.entries.forEach { font ->
                        val selected = localPrefs.fontCatalog == font
                        Surface(
                            shape = RoundedCornerShape(MeroRadius.pill),
                            color = if (selected) colors.primary else colors.surface2,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(MeroRadius.pill))
                                .clickable { onSelectFontCatalog(font) }
                        ) {
                            Text(
                                text = if (isNe) font.labelNe else font.labelEn,
                                style = MeroType.Caption.copy(
                                    fontFamily = font.fontFamily,
                                    color = if (selected) colors.onPrimary else colors.text,
                                    fontWeight = FontWeight.Medium
                                ),
                                modifier = Modifier.padding(horizontal = MeroSpacing.md, vertical = MeroSpacing.sm)
                            )
                        }
                    }
                }

                Text(text = s.themeModeLabel, style = MeroType.Body.copy(color = colors.text, fontWeight = FontWeight.Medium))
                Row(horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm), modifier = Modifier.fillMaxWidth()) {
                    MeroChip(
                        label = s.modeSystem,
                        selected = localPrefs.themeMode == MeroThemeMode.SYSTEM,
                        onClick = { onSelectThemeMode(MeroThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f)
                    )
                    MeroChip(
                        label = s.modeLight,
                        selected = localPrefs.themeMode == MeroThemeMode.LIGHT,
                        onClick = { onSelectThemeMode(MeroThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f)
                    )
                    MeroChip(
                        label = s.modeDark,
                        selected = localPrefs.themeMode == MeroThemeMode.DARK,
                        onClick = { onSelectThemeMode(MeroThemeMode.DARK) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Native Android System Biometric / Device PIN App Lock
            MeroCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fingerprint,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(text = s.appLockTitle, style = MeroType.Heading.copy(color = colors.text))
                }
                ToggleRow(
                    label = s.appLockToggle,
                    checked = localPrefs.appLockEnabled,
                    onCheckedChange = { enable ->
                        val activity = context.findFragmentActivity()
                        if (activity == null) {
                            onExportSuccessToast(
                                if (isNe) "यन्त्र प्रमाणीकरण उपलब्ध छैन।" else "Device authentication is unavailable here."
                            )
                            return@ToggleRow
                        }
                        if (!BiometricLockHelper.canAuthenticate(context)) {
                            onExportSuccessToast(
                                if (isNe) "पहिले फोनको सेटिङमा PIN, Pattern वा Fingerprint सेट गर्नुहोस्।"
                                else "Set up fingerprint, face, or device PIN in Android Settings first."
                            )
                            return@ToggleRow
                        }
                        BiometricLockHelper.authenticate(
                            activity = activity,
                            title = s.appLockTitle,
                            subtitle = if (enable) s.appLockToggle else s.unlockAppButton,
                            description = s.appLockSubtitle,
                            onSuccess = { onToggleAppLock(enable) },
                            onError = { err -> onExportSuccessToast(err) }
                        )
                    }
                )
                Text(
                    text = s.appLockSubtitle,
                    style = MeroType.Caption.copy(color = colors.textMuted)
                )
            }

            // Privacy -> Disappearing Media
            MeroCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = s.privacySectionTitle,
                        style = MeroType.Heading.copy(color = colors.text)
                    )
                }
                val activeDisappearingLabel = DisappearingMediaPresets.formatDurationLabel(
                    durationSec = localPrefs.disappearingMediaDurationSec,
                    isNepali = isNe
                )
                MeroListItem(
                    title = s.disappearingMediaLabel,
                    subtitle = s.disappearingMediaSubtitle,
                    leadingIcon = Icons.Filled.Timer,
                    trailingText = activeDisappearingLabel,
                    onClick = { showDisappearingDialog = true },
                    testTag = "settings_disappearing_media_row"
                )
                Surface(
                    shape = RoundedCornerShape(MeroRadius.small),
                    color = colors.surface2,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = s.disappearingMediaPolicyNote,
                        style = MeroType.Caption.copy(color = colors.textMuted),
                        modifier = Modifier.padding(MeroSpacing.md)
                    )
                }
            }

            // Preferences & Privacy Controls
            MeroCard {
                ToggleRow(
                    label = s.bikramSambatToggle,
                    checked = localPrefs.useBikramSambat,
                    onCheckedChange = { onToggleBoolean("useBikramSambat", it) }
                )
                ToggleRow(
                    label = s.reducedMotionToggle,
                    checked = localPrefs.reducedMotion,
                    onCheckedChange = { onToggleBoolean("reducedMotion", it) }
                )
                ToggleRow(
                    label = s.visibilityToggle,
                    checked = privateUser?.visibility != "hidden",
                    onCheckedChange = onToggleVisibility
                )
                ToggleRow(
                    label = s.notificationsToggle,
                    checked = privateUser?.notificationsEnabled ?: true,
                    onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                onToggleBoolean("notificationsEnabled", true)
                            } else {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            onToggleBoolean("notificationsEnabled", enable)
                        }
                    }
                )
                ToggleRow(
                    label = s.discreetNotificationsToggle,
                    checked = privateUser?.discreetNotifications ?: true,
                    onCheckedChange = { onToggleBoolean("discreetNotifications", it) }
                )
                ToggleRow(
                    label = s.quietHoursToggle,
                    checked = privateUser?.quietHoursEnabled ?: false,
                    onCheckedChange = { onToggleBoolean("quietHoursEnabled", it) }
                )
                ToggleRow(
                    label = s.showOnlineStatusToggle,
                    checked = localPrefs.showOnlineStatus,
                    onCheckedChange = { enabled ->
                        MeroSoundAndHapticHelper.triggerHaptic(context, enabled = localPrefs.hapticFeedbackEnabled)
                        onToggleOnlineStatus(enabled)
                    }
                )
                ToggleRow(
                    label = s.hapticFeedbackToggle,
                    checked = localPrefs.hapticFeedbackEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) MeroSoundAndHapticHelper.triggerHaptic(context, enabled = true, strong = true)
                        onToggleHaptics(enabled)
                    }
                )
                ToggleRow(
                    label = s.dailyRemindersToggle,
                    checked = localPrefs.dailyRemindersEnabled,
                    onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                onToggleDailyReminders(true)
                            } else {
                                reminderPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            onToggleDailyReminders(enable)
                        }
                    }
                )
            }

            // Custom Event Reminders, Match & Call Automation (v7.5,EXTREME)
            MeroCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = if (isNe) "स्वचालन र अनुकूल रिमाइन्डर" else "Match, Call & Event Automation",
                        style = MeroType.Heading.copy(color = colors.text)
                    )
                }

                MeroListItem(
                    title = s.customRemindersTitle,
                    subtitle = s.customRemindersSubtitle,
                    leadingIcon = Icons.Filled.DateRange,
                    onClick = onOpenCustomReminders,
                    testTag = "settings_custom_reminders_row"
                )

                ToggleRow(
                    label = s.fixedMatchToggleLabel,
                    checked = localPrefs.fixedMatchEnabled,
                    onCheckedChange = { enabled ->
                        MeroSoundAndHapticHelper.triggerHaptic(context, enabled = localPrefs.hapticFeedbackEnabled)
                        onToggleFixedMatch(enabled)
                    },
                    switchTestTag = "settings_fixed_match_switch"
                )
                Text(
                    text = if (localPrefs.fixedMatchEnabled) s.fixedMatchToggleSubtitleOn else s.fixedMatchToggleSubtitleOff,
                    style = MeroType.Caption.copy(color = colors.textMuted)
                )

                if (hasFixedMatch) {
                    Surface(
                        shape = RoundedCornerShape(MeroRadius.small),
                        color = colors.surface2,
                        border = BorderStroke(1.dp, colors.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_fixed_match_banner")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                            modifier = Modifier.padding(MeroSpacing.md)
                        ) {
                            Text(
                                text = s.fixedMatchTitle,
                                style = MeroType.Heading.copy(color = colors.primary)
                            )
                            Text(
                                text = String.format(
                                    s.fixedMatchActiveBanner,
                                    fixedMatchPartnerName.ifBlank { if (isNe) "तपाईंको जोडी" else "your match" }
                                ),
                                style = MeroType.Caption.copy(color = colors.text, fontWeight = FontWeight.Medium)
                            )
                            MeroSecondaryButton(
                                text = s.openActiveChatButton,
                                onClick = onOpenActiveMatchChat,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "settings_open_active_chat_button"
                            )
                        }
                    }
                }

                ToggleRow(
                    label = s.autoAcceptInterestsToggle,
                    checked = localPrefs.autoAcceptInterests,
                    onCheckedChange = { enabled ->
                        MeroSoundAndHapticHelper.triggerHaptic(context, enabled = localPrefs.hapticFeedbackEnabled)
                        onToggleAutoAcceptInterests(enabled)
                    },
                    switchTestTag = "settings_auto_accept_interests_switch"
                )
                Text(
                    text = s.autoAcceptInterestsSubtitle,
                    style = MeroType.Caption.copy(color = colors.textMuted)
                )

                ToggleRow(
                    label = s.callAutoApproveToggle,
                    checked = localPrefs.callAutoApproveEnabled,
                    onCheckedChange = { enabled ->
                        MeroSoundAndHapticHelper.triggerHaptic(context, enabled = localPrefs.hapticFeedbackEnabled)
                        onUpdateCallAutoApprove(enabled, null)
                    },
                    switchTestTag = "settings_call_auto_approve_switch"
                )

                if (localPrefs.callAutoApproveEnabled) {
                    var delayDraft by remember(localPrefs.callAutoApproveDelaySec) {
                        mutableStateOf(localPrefs.callAutoApproveDelaySec.toString())
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs)
                    ) {
                        listOf(3, 5, 10, 20, 30, 60).forEach { sec ->
                            MeroChip(
                                label = "${sec}s",
                                selected = localPrefs.callAutoApproveDelaySec == sec,
                                onClick = {
                                    delayDraft = sec.toString()
                                    onUpdateCallAutoApprove(null, sec)
                                },
                                testTag = "settings_call_auto_preset_$sec"
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MeroInput(
                            label = s.callAutoApproveDelayLabel,
                            value = delayDraft,
                            onValueChange = { raw -> delayDraft = raw.filter { it.isDigit() }.take(3) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            testTag = "settings_call_auto_approve_seconds_input"
                        )
                        MeroSecondaryButton(
                            text = s.confirm,
                            onClick = {
                                val parsed = (delayDraft.toIntOrNull() ?: 5).coerceIn(1, 300)
                                delayDraft = parsed.toString()
                                onUpdateCallAutoApprove(null, parsed)
                                onExportSuccessToast(
                                    if (isNe) "कल स्वतः स्वीकृति समय: ${parsed}s" else "Call auto-approve timer set to ${parsed}s"
                                )
                            },
                            testTag = "settings_call_auto_approve_apply"
                        )
                    }
                }
            }

            // Calling, Messaging & Notification Ringtones
            MeroCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(text = s.ringtonesSectionTitle, style = MeroType.Heading.copy(color = colors.text))
                }
                RingtoneChannelPicker(
                    channel = "call",
                    title = s.callRingtoneLabel,
                    selectedId = localPrefs.callRingtoneId,
                    customUri = localPrefs.callCustomRingtoneUri,
                    isNepali = isNe,
                    hapticEnabled = localPrefs.hapticFeedbackEnabled,
                    onSelectBuiltInOrDefault = { id ->
                        onSelectRingtone("call", id, null)
                        MeroSoundAndHapticHelper.playOneShotTone(context, "call", id, "")
                    },
                    onPickCustom = {
                        pendingCustomChannel = "call"
                        customAudioPicker.launch(arrayOf("audio/*"))
                    }
                )
                RingtoneChannelPicker(
                    channel = "message",
                    title = s.messageRingtoneLabel,
                    selectedId = localPrefs.messageRingtoneId,
                    customUri = localPrefs.messageCustomRingtoneUri,
                    isNepali = isNe,
                    hapticEnabled = localPrefs.hapticFeedbackEnabled,
                    onSelectBuiltInOrDefault = { id ->
                        onSelectRingtone("message", id, null)
                        MeroSoundAndHapticHelper.playOneShotTone(context, "message", id, "")
                    },
                    onPickCustom = {
                        pendingCustomChannel = "message"
                        customAudioPicker.launch(arrayOf("audio/*"))
                    }
                )
                RingtoneChannelPicker(
                    channel = "notification",
                    title = s.notificationRingtoneLabel,
                    selectedId = localPrefs.notificationRingtoneId,
                    customUri = localPrefs.notificationCustomRingtoneUri,
                    isNepali = isNe,
                    hapticEnabled = localPrefs.hapticFeedbackEnabled,
                    onSelectBuiltInOrDefault = { id ->
                        onSelectRingtone("notification", id, null)
                        MeroSoundAndHapticHelper.playOneShotTone(context, "notification", id, "")
                    },
                    onPickCustom = {
                        pendingCustomChannel = "notification"
                        customAudioPicker.launch(arrayOf("audio/*"))
                    }
                )
            }

            // Permissions & System Access Hub
            MeroCard {
                Text(text = s.permissionsHubTitle, style = MeroType.Heading.copy(color = colors.text))
                val key = permissionRefreshKey
                val camGranted = remember(key) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
                }
                val micGranted = remember(key) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                }
                val locGranted = remember(key) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                        PackageManager.PERMISSION_GRANTED
                }
                val notifGranted = remember(key) {
                    MeroNotificationHelper.hasNotificationPermission(context)
                }

                PermissionStatusRow(
                    icon = Icons.Filled.CameraAlt,
                    label = if (isNe) "क्यामेरा (फोटो र विचार)" else "Camera (Photos & Moments)",
                    granted = camGranted,
                    grantedText = s.permissionGranted,
                    grantText = s.permissionRequest,
                    onGrant = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) }
                )
                PermissionStatusRow(
                    icon = Icons.Filled.Mic,
                    label = if (isNe) "माइक्रोफोन (आवाज सन्देश)" else "Microphone (Voice Notes)",
                    granted = micGranted,
                    grantedText = s.permissionGranted,
                    grantText = s.permissionRequest,
                    onGrant = { audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                )
                PermissionStatusRow(
                    icon = Icons.Filled.LocationOn,
                    label = if (isNe) "शहर पत्ता (अनुमानात्मक स्थान)" else "Coarse City Location",
                    granted = locGranted,
                    grantedText = s.permissionGranted,
                    grantText = s.permissionRequest,
                    onGrant = { locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
                )
                PermissionStatusRow(
                    icon = Icons.Filled.Notifications,
                    label = if (isNe) "पुश सूचनाहरू" else "Push Notifications",
                    granted = notifGranted,
                    grantedText = s.permissionGranted,
                    grantText = s.permissionRequest,
                    onGrant = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onToggleBoolean("notificationsEnabled", true)
                        }
                    }
                )
                PermissionStatusRow(
                    icon = Icons.Filled.FolderOpen,
                    label = if (isNe) "फोटो र ग्यालरी फोल्डर (Zero-Permission Picker)"
                    else "Gallery & All Folders (System Photo & Folder Picker)",
                    granted = true,
                    grantedText = s.permissionGranted,
                    grantText = s.permissionGranted,
                    onGrant = {}
                )
            }

            // Blocked Users
            if (blockedUsers.isNotEmpty()) {
                MeroCard {
                    Text(text = s.blockedUsersLabel, style = MeroType.Heading.copy(color = colors.text))
                    blockedUsers.forEach { block ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = block.blockedUid.take(12) + "…",
                                style = MeroType.Body.copy(color = colors.textMuted),
                                modifier = Modifier.weight(1f)
                            )
                            MeroSecondaryButton(
                                text = s.unblock,
                                onClick = { onUnblockUser(block.blockedUid) }
                            )
                        }
                    }
                }
            }

            // Version & GitHub Updates (v7.5,EXTREME)
            MeroCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = s.appUpdatesSectionTitle,
                        style = MeroType.Heading.copy(color = colors.text)
                    )
                }
                Text(
                    text = if (isNe) {
                        "स्थापित संस्करण: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                    } else {
                        "Installed version: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                    },
                    style = MeroType.Body.copy(color = colors.textMuted)
                )
                if (latestReleaseInfo != null) {
                    Surface(
                        shape = RoundedCornerShape(MeroRadius.small),
                        color = colors.surface2,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (latestReleaseInfo.isUpdateAvailable) {
                                "${s.updateAvailableTitle} (${latestReleaseInfo.latestVersionLabel})"
                            } else {
                                "${s.upToDateMessage} (${latestReleaseInfo.latestVersionLabel})"
                            },
                            style = MeroType.Caption.copy(
                                color = if (latestReleaseInfo.isUpdateAvailable) colors.primary else colors.success,
                                fontWeight = FontWeight.Medium
                            ),
                            modifier = Modifier.padding(MeroSpacing.md)
                        )
                    }
                }
                ToggleRow(
                    label = s.autoUpdateCheckToggle,
                    checked = localPrefs.autoUpdateCheckEnabled,
                    onCheckedChange = { enabled ->
                        MeroSoundAndHapticHelper.triggerHaptic(context, enabled = localPrefs.hapticFeedbackEnabled)
                        onToggleAutoUpdateCheck(enabled)
                    }
                )
                MeroSecondaryButton(
                    text = if (isCheckingUpdate) {
                        if (isNe) "GitHub मा जाँच हुँदैछ..." else "Checking GitHub..."
                    } else {
                        s.checkGithubUpdateButton
                    },
                    leadingIcon = Icons.Filled.Refresh,
                    enabled = !isCheckingUpdate,
                    onClick = onCheckGithubUpdates,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "settings_check_github_updates"
                )
                val targetApkUrl = GitHubUpdateManager.TARGET_RELEASE_URL
                MeroButton(
                    text = s.downloadLatestGithubButton,
                    leadingIcon = Icons.Filled.Download,
                    onClick = { onDownloadLatestFromGithub(targetApkUrl) },
                    testTag = "settings_download_latest_github"
                )
                MeroSecondaryButton(
                    text = s.viewWhatsNewButton,
                    onClick = onOpenDisclaimerWhatsNew,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "settings_view_whats_new"
                )
            }

            // Account Actions (Export, Sign Out, Delete)
            MeroCard {
                MeroListItem(
                    title = s.exportDataLabel,
                    leadingIcon = Icons.Filled.Download,
                    onClick = { showExportDialog = true },
                    testTag = "settings_export_data"
                )
                MeroListItem(
                    title = s.signOutLabel,
                    leadingIcon = Icons.AutoMirrored.Filled.ExitToApp,
                    onClick = onSignOut,
                    testTag = "settings_sign_out"
                )
                MeroListItem(
                    title = s.deleteAccountLabel,
                    leadingIcon = Icons.Filled.DeleteForever,
                    isDanger = true,
                    onClick = { showDeleteConfirm = true },
                    testTag = "settings_delete_account"
                )
            }
        }
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = dialogContainerColor,
            title = {
                Text(
                    text = s.exportDataLabel,
                    style = MeroType.Heading.copy(color = colors.text)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(MeroSpacing.sm)) {
                    Text(
                        text = if (isNe) "आफ्नो डेटा निर्यात गर्न फाइल ढाँचा छान्नुहोस्:" else "Choose a file format for your personal data export:",
                        style = MeroType.Body.copy(color = colors.textMuted)
                    )
                    ExportFormat.entries.forEach { fmt ->
                        MeroSecondaryButton(
                            text = if (isNe) fmt.labelNe else fmt.labelEn,
                            leadingIcon = Icons.Filled.Download,
                            onClick = {
                                showExportDialog = false
                                val fileName = "mero-mayalu-export.${fmt.extension}"
                                when (fmt) {
                                    ExportFormat.PDF -> pdfExportLauncher.launch(fileName)
                                    ExportFormat.CSV -> csvExportLauncher.launch(fileName)
                                    ExportFormat.TXT -> txtExportLauncher.launch(fileName)
                                    ExportFormat.JSON -> jsonExportLauncher.launch(fileName)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "export_format_${fmt.extension}"
                        )
                    }
                }
            },
            confirmButton = {
                MeroButton(
                    text = s.cancel,
                    onClick = { showExportDialog = false }
                )
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = dialogContainerColor,
            title = { Text(s.deleteAccountLabel, style = MeroType.Heading.copy(color = colors.danger)) },
            text = { Text(s.deleteAccountConfirm, style = MeroType.Body.copy(color = colors.text)) },
            confirmButton = {
                MeroButton(
                    text = s.confirm,
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    testTag = "confirm_delete_account"
                )
            },
            dismissButton = {
                MeroSecondaryButton(
                    text = s.cancel,
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    if (showDisappearingDialog) {
        DisappearingMediaPickerDialog(
            currentDurationSec = localPrefs.disappearingMediaDurationSec,
            isNepali = isNe,
            title = s.disappearingMediaLabel,
            subtitle = s.disappearingMediaSubtitle,
            policyNote = s.disappearingMediaPolicyNote,
            confirmLabel = s.confirm,
            cancelLabel = s.cancel,
            onSelectDuration = { sec ->
                showDisappearingDialog = false
                MeroSoundAndHapticHelper.triggerHaptic(context, enabled = localPrefs.hapticFeedbackEnabled)
                onSelectDisappearingMediaDuration(sec)
            },
            onDismiss = { showDisappearingDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisappearingMediaPickerDialog(
    currentDurationSec: Long,
    isNepali: Boolean,
    title: String,
    subtitle: String,
    policyNote: String,
    confirmLabel: String,
    cancelLabel: String,
    onSelectDuration: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalMeroColors.current
    val isCurrentPreset = DisappearingMediaPresets.isStandardPreset(currentDurationSec)
    var useCustom by remember(currentDurationSec) { mutableStateOf(!isCurrentPreset && currentDurationSec > 0L) }
    var selectedPresetSec by remember(currentDurationSec) { mutableLongStateOf(currentDurationSec) }

    val initialUnit = remember(currentDurationSec) {
        when {
            currentDurationSec > 0L && currentDurationSec % 86400L == 0L -> CustomDurationUnit.DAYS
            currentDurationSec > 0L && currentDurationSec % 3600L == 0L -> CustomDurationUnit.HOURS
            else -> CustomDurationUnit.MINUTES
        }
    }
    val initialAmount = remember(currentDurationSec, initialUnit) {
        if (!isCurrentPreset && currentDurationSec > 0L) {
            (currentDurationSec / initialUnit.secondsPerUnit).coerceAtLeast(1L).toString()
        } else {
            "20"
        }
    }
    var customAmountText by remember(currentDurationSec) { mutableStateOf(initialAmount) }
    var customUnit by remember(currentDurationSec) { mutableStateOf(initialUnit) }
    var customError by remember { mutableStateOf<String?>(null) }

    val dialogBg = if (com.example.core.designsystem.LocalMeroUiStyle.current == MeroUiStyle.GLASSMORPHISM) {
        colors.surface.copy(alpha = 0.94f)
    } else {
        colors.surface
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogBg,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = title,
                    style = MeroType.Heading.copy(color = colors.text)
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(MeroSpacing.md),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = subtitle,
                    style = MeroType.Body.copy(color = colors.textMuted)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DisappearingMediaPresets.ALL.forEach { preset ->
                        val isSelected = !useCustom && selectedPresetSec == preset.durationSec
                        MeroChip(
                            label = if (isNepali) preset.labelNe else preset.labelEn,
                            selected = isSelected,
                            leadingIcon = if (isSelected) Icons.Filled.Check else null,
                            onClick = {
                                useCustom = false
                                customError = null
                                selectedPresetSec = preset.durationSec
                            },
                            testTag = "disappearing_preset_${preset.id}"
                        )
                    }
                    MeroChip(
                        label = if (isNepali) "कस्टम अवधि" else "Custom duration",
                        selected = useCustom,
                        leadingIcon = if (useCustom) Icons.Filled.Check else Icons.Filled.Timer,
                        onClick = {
                            useCustom = true
                            customError = null
                        },
                        testTag = "disappearing_preset_custom"
                    )
                }

                if (useCustom) {
                    MeroInput(
                        label = if (isNepali) "अवधि संख्या" else "Duration amount",
                        value = customAmountText,
                        onValueChange = { raw ->
                            customAmountText = raw.filter { it.isDigit() }.take(4)
                            customError = null
                        },
                        placeholder = "e.g. 20",
                        error = customError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        testTag = "custom_disappearing_amount_input"
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs)
                    ) {
                        CustomDurationUnit.entries.forEach { unit ->
                            MeroChip(
                                label = if (isNepali) unit.labelNe else unit.labelEn,
                                selected = customUnit == unit,
                                onClick = {
                                    customUnit = unit
                                    customError = null
                                },
                                testTag = "custom_disappearing_unit_${unit.name.lowercase()}"
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(MeroRadius.small),
                    color = colors.surface2,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = policyNote,
                        style = MeroType.Caption.copy(color = colors.textMuted),
                        modifier = Modifier.padding(MeroSpacing.md)
                    )
                }
            }
        },
        confirmButton = {
            MeroButton(
                text = confirmLabel,
                onClick = {
                    if (useCustom) {
                        val parsed = customAmountText.trim().toIntOrNull() ?: 0
                        if (parsed <= 0) {
                            customError = if (isNepali) "कम्तीमा १ राख्नुहोस्।" else "Enter 1 or greater."
                            return@MeroButton
                        }
                        val sec = DisappearingMediaPresets.customDurationToSeconds(parsed, customUnit)
                        onSelectDuration(sec)
                    } else {
                        onSelectDuration(selectedPresetSec)
                    }
                },
                testTag = "disappearing_apply_button"
            )
        },
        dismissButton = {
            MeroSecondaryButton(
                text = cancelLabel,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    )
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String? = null
) {
    val colors = LocalMeroColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MeroType.Body.copy(color = colors.text),
            modifier = Modifier
                .weight(1f)
                .padding(end = MeroSpacing.sm)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
        )
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    label: String,
    granted: Boolean,
    grantedText: String,
    grantText: String,
    onGrant: () -> Unit
) {
    val colors = LocalMeroColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MeroType.Caption.copy(color = colors.text),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(MeroRadius.pill),
            color = if (granted) colors.surface2 else colors.primary,
            border = if (granted) BorderStroke(1.dp, colors.success) else null,
            modifier = Modifier
                .defaultMinSize(minHeight = 40.dp)
                .clip(RoundedCornerShape(MeroRadius.pill))
                .clickable(enabled = !granted, onClick = onGrant)
        ) {
            Text(
                text = if (granted) grantedText else grantText,
                style = MeroType.Caption.copy(
                    color = if (granted) colors.success else colors.onPrimary,
                    fontWeight = FontWeight.Medium
                ),
                modifier = Modifier.padding(horizontal = MeroSpacing.md, vertical = MeroSpacing.sm)
            )
        }
    }
}

private tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RingtoneChannelPicker(
    channel: String,
    title: String,
    selectedId: String,
    customUri: String,
    isNepali: Boolean,
    hapticEnabled: Boolean,
    onSelectBuiltInOrDefault: (String) -> Unit,
    onPickCustom: () -> Unit
) {
    val colors = LocalMeroColors.current
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs)) {
        Text(
            text = title,
            style = MeroType.Body.copy(color = colors.text, fontWeight = FontWeight.Medium)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MeroSpacing.xs)
        ) {
            MeroRingtoneCatalog.options.forEach { option ->
                val isSelected = selectedId == option.id
                val baseLabel = if (isNepali) option.labelNe else option.labelEn
                val displayLabel = if (option.id == MeroRingtoneCatalog.ID_CUSTOM && isSelected && customUri.isNotBlank()) {
                    "$baseLabel ✓"
                } else {
                    baseLabel
                }
                MeroChip(
                    label = displayLabel,
                    selected = isSelected,
                    onClick = {
                        MeroSoundAndHapticHelper.triggerHaptic(context, enabled = hapticEnabled)
                        if (option.id == MeroRingtoneCatalog.ID_CUSTOM) {
                            onPickCustom()
                        } else {
                            onSelectBuiltInOrDefault(option.id)
                        }
                    },
                    testTag = "ringtone_${channel}_${option.id}"
                )
            }
        }
    }
}
