package com.example.feature.media

import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.core.designsystem.LocalMeroColors
import com.example.core.designsystem.MeroButton
import com.example.core.designsystem.MeroRadius
import com.example.core.designsystem.MeroSpacing
import com.example.core.designsystem.MeroType
import com.example.core.domain.ChatMessage
import com.example.core.media.DisappearingMediaEvaluator
import com.example.core.media.DisappearingMediaPresets
import com.example.core.media.MediaDownloadState
import com.example.core.media.MediaStoreDownloadHelper
import com.example.core.media.MeroStorageMediaManager
import com.example.core.media.TrustedClock
import com.example.core.util.MediaFormatters
import com.example.core.util.MediaHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun MeroVideoPlayerDialog(
    message: ChatMessage,
    isNepali: Boolean,
    downloadState: MediaDownloadState,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
    conversationId: String = ""
) {
    val context = LocalContext.current
    val colors = LocalMeroColors.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isFullscreen by remember(message.id) { mutableStateOf(false) }
    var isBuffering by remember(message.id) { mutableStateOf(true) }
    var isPlaying by remember(message.id) { mutableStateOf(false) }
    var hasEnded by remember(message.id) { mutableStateOf(false) }
    var errorMessage by remember(message.id) { mutableStateOf<String?>(null) }
    var reloadNonce by remember(message.id) { mutableIntStateOf(0) }
    var forceLocalFallback by remember(message.id) { mutableStateOf(false) }
    var attemptedLocalFallback by remember(message.id) { mutableStateOf(false) }

    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember(message.id) {
        val known = if (message.mediaDurationMs > 0L) message.mediaDurationMs else message.audioDurationSec * 1000L
        mutableLongStateOf(known.coerceAtLeast(0L))
    }
    var userScrubbing by remember { mutableStateOf(false) }
    var scrubMs by remember { mutableLongStateOf(0L) }

    var volume by remember { mutableFloatStateOf(1f) }
    var isMuted by remember { mutableStateOf(false) }

    var videoW by remember(message.id) { mutableIntStateOf(message.mediaWidth) }
    var videoH by remember(message.id) { mutableIntStateOf(message.mediaHeight) }

    val exoPlayer = remember(message.id) {
        ExoPlayer.Builder(context)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    LaunchedEffect(message.id, reloadNonce, forceLocalFallback) {
        isBuffering = true
        errorMessage = null
        hasEnded = false
        val cachedLocal = MeroStorageMediaManager.findCachedMediaFile(context, message.id)
        val uriResult = when {
            cachedLocal != null -> Result.success(android.net.Uri.fromFile(cachedLocal))
            !forceLocalFallback &&
                (message.mediaUrl.startsWith("http://") || message.mediaUrl.startsWith("https://")) -> {
                Result.success(android.net.Uri.parse(message.mediaUrl))
            }
            else -> {
                MeroStorageMediaManager.resolvePlayableLocalFile(
                    context = context,
                    message = message,
                    conversationIdHint = conversationId
                ).map { android.net.Uri.fromFile(it) }
            }
        }
        val uri = uriResult.getOrNull()
        if (uri == null) {
            isBuffering = false
            errorMessage = if (isNepali) {
                "भिडियो लोड गर्न सकिएन। कृपया इन्टरनेट जाँच गरी पुनः प्रयास गर्नुहोस्।"
            } else {
                "Could not load video. Check your connection and tap Retry."
            }
            return@LaunchedEffect
        }
        exoPlayer.setMediaItem(MediaItem.fromUri(uri))
        exoPlayer.volume = if (isMuted) 0f else volume
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    DisposableEffect(exoPlayer, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        isBuffering = true
                    }
                    Player.STATE_READY -> {
                        isBuffering = false
                        hasEnded = false
                        val realDur = exoPlayer.duration
                        if (realDur != C.TIME_UNSET && realDur > 0L) {
                            durationMs = realDur
                        }
                    }
                    Player.STATE_ENDED -> {
                        isBuffering = false
                        hasEnded = true
                        isPlaying = false
                        positionMs = durationMs
                    }
                    else -> Unit
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoW = videoSize.width
                    videoH = videoSize.height
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (!attemptedLocalFallback &&
                    (message.mediaUrl.isNotBlank() ||
                        message.mediaStoragePath.isNotBlank() ||
                        message.mediaChunkCount > 0 ||
                        message.mediaData.isNotBlank())
                ) {
                    attemptedLocalFallback = true
                    forceLocalFallback = true
                    isBuffering = true
                    reloadNonce += 1
                    return
                }
                isBuffering = false
                isPlaying = false
                errorMessage = if (isNepali) {
                    "भिडियो प्ले गर्न समस्या भयो (${error.errorCodeName})। पुनः प्रयास गर्नुहोस्।"
                } else {
                    "Video playback error (${error.errorCodeName}). Tap Retry."
                }
            }
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> exoPlayer.pause()
                else -> Unit
            }
        }
        exoPlayer.addListener(listener)
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            if (!userScrubbing) {
                val cur = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: durationMs
                if (dur > 0L) durationMs = dur
                if (!hasEnded) positionMs = cur.coerceAtMost(durationMs.coerceAtLeast(cur))
            }
            delay(150L)
        }
    }

    val expiresAtMs = remember(message) { DisappearingMediaEvaluator.computeExpiresAtMs(message) }
    var countdownText by remember { mutableStateOf("") }
    if (expiresAtMs != null) {
        LaunchedEffect(expiresAtMs, isNepali) {
            while (true) {
                countdownText = DisappearingMediaPresets.formatRemainingCountdown(
                    expiresAtMs = expiresAtMs,
                    trustedNowMs = TrustedClock.currentTrustedTimeMs(),
                    isNepali = isNepali
                )
                delay(1000L)
            }
        }
    }

    val aspectRatio = MediaFormatters.computeDisplayAspectRatio(videoW, videoH) ?: (16f / 9f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = true)
    ) {
        Surface(
            modifier = if (isFullscreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(MeroSpacing.lg)
                    .clip(RoundedCornerShape(MeroRadius.card))
            },
            color = Color.Black,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .then(if (isFullscreen) Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding() else Modifier.fillMaxWidth())
                    .padding(MeroSpacing.md),
                verticalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
                    ) {
                        Text(
                            text = if (isNepali) "HD भिडियो प्लेयर" else "HD Video Player",
                            style = MeroType.Heading.copy(color = Color.White),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (countdownText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(MeroRadius.pill),
                                color = colors.primary
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                                    modifier = Modifier.padding(horizontal = MeroSpacing.sm, vertical = MeroSpacing.xs)
                                ) {
                                    Icon(
                                        Icons.Default.Timer,
                                        contentDescription = null,
                                        tint = colors.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = countdownText,
                                        style = MeroType.Caption.copy(color = colors.onPrimary, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs)) {
                        IconButton(
                            onClick = onDownload,
                            modifier = Modifier.size(48.dp).testTag("video_download_button")
                        ) {
                            when (downloadState) {
                                is MediaDownloadState.Progress -> CircularProgressIndicator(
                                    progress = { downloadState.fraction },
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                else -> Icon(
                                    Icons.Default.Download,
                                    contentDescription = if (isNepali) "भिडियो सेभ गर्नुहोस्" else "Save Video",
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = { isFullscreen = !isFullscreen },
                            modifier = Modifier.size(48.dp).testTag("video_fullscreen_button")
                        ) {
                            Icon(
                                if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = if (isNepali) "फुलस्क्रिन" else "Fullscreen",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp).testTag("video_close_button")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = if (isNepali) "बन्द गर्नुहोस्" else "Close",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Native Media3 Video Surface preserving original aspect ratio cleanly
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = if (isFullscreen) {
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(MeroRadius.small))
                            .background(Color.Black)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 440.dp)
                            .aspectRatio(aspectRatio, matchHeightConstraintsFirst = aspectRatio < 1f)
                            .clip(RoundedCornerShape(MeroRadius.small))
                            .background(Color.Black)
                    }
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                player = exoPlayer
                                setKeepContentOnPlayerReset(true)
                            }
                        },
                        update = { view ->
                            if (view.player !== exoPlayer) view.player = exoPlayer
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (isBuffering && errorMessage == null) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(40.dp))
                    }

                    errorMessage?.let { err ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(MeroSpacing.sm),
                            modifier = Modifier
                                .padding(MeroSpacing.lg)
                                .background(Color(0xFF1A1014), RoundedCornerShape(MeroRadius.card))
                                .padding(MeroSpacing.lg)
                        ) {
                            Text(
                                text = err,
                                style = MeroType.Body.copy(color = Color.White)
                            )
                            MeroButton(
                                text = if (isNepali) "पुनः प्रयास गर्नुहोस्" else "Retry",
                                leadingIcon = Icons.Default.Refresh,
                                onClick = { reloadNonce++ }
                            )
                        }
                    }
                }

                // Seek bar + Current & Total time
                val safeDuration = durationMs.coerceAtLeast(1L)
                val displayPos = if (userScrubbing) scrubMs else positionMs.coerceIn(0L, safeDuration)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
                ) {
                    Text(
                        text = MediaFormatters.formatDuration(displayPos),
                        style = MeroType.Caption.copy(color = Color.White)
                    )
                    Slider(
                        value = displayPos.toFloat() / safeDuration.toFloat(),
                        onValueChange = { fraction ->
                            userScrubbing = true
                            scrubMs = (fraction * safeDuration).toLong()
                        },
                        onValueChangeFinished = {
                            userScrubbing = false
                            hasEnded = false
                            exoPlayer.seekTo(scrubMs)
                            positionMs = scrubMs
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = colors.primary,
                            inactiveTrackColor = Color(0xFF555555)
                        ),
                        modifier = Modifier.weight(1f).testTag("video_seek_slider")
                    )
                    Text(
                        text = MediaFormatters.formatDuration(durationMs),
                        style = MeroType.Caption.copy(color = Color.White)
                    )
                }

                // Transport + Volume + Mute controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            if (hasEnded) {
                                hasEnded = false
                                exoPlayer.seekTo(0L)
                                exoPlayer.play()
                            } else if (isPlaying) {
                                exoPlayer.pause()
                            } else {
                                exoPlayer.play()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.primary)
                            .testTag("video_play_pause_button")
                    ) {
                        Icon(
                            imageVector = when {
                                hasEnded -> Icons.Default.Replay
                                isPlaying -> Icons.Default.Pause
                                else -> Icons.Default.PlayArrow
                            },
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = colors.onPrimary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs),
                        modifier = Modifier.weight(1f).padding(start = MeroSpacing.md)
                    ) {
                        IconButton(
                            onClick = {
                                isMuted = !isMuted
                                exoPlayer.volume = if (isMuted) 0f else volume
                            },
                            modifier = Modifier.size(48.dp).testTag("video_mute_button")
                        ) {
                            Icon(
                                if (isMuted || volume <= 0.01f) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                contentDescription = if (isMuted) "Unmute" else "Mute",
                                tint = Color.White
                            )
                        }
                        Slider(
                            value = if (isMuted) 0f else volume,
                            onValueChange = { v ->
                                isMuted = v <= 0.01f
                                volume = v
                                exoPlayer.volume = v
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color(0xFF555555)
                            ),
                            modifier = Modifier.weight(1f).testTag("video_volume_slider")
                        )
                    }
                }

                // Download feedback line if saved or errored
                when (downloadState) {
                    is MediaDownloadState.Saved -> {
                        Text(
                            text = if (isNepali) {
                                "✓ ${downloadState.folderLabel} मा सेभ भयो (${downloadState.fileName})"
                            } else {
                                "✓ Saved in ${downloadState.folderLabel} (${downloadState.fileName})"
                            },
                            style = MeroType.Caption.copy(color = colors.success)
                        )
                    }
                    is MediaDownloadState.Error -> {
                        Text(
                            text = if (isNepali) downloadState.messageNe else downloadState.messageEn,
                            style = MeroType.Caption.copy(color = colors.danger)
                        )
                    }
                    else -> Unit
                }
            }
        }
    }
}

@Composable
fun MeroFullscreenPhotoViewer(
    message: ChatMessage,
    isNepali: Boolean,
    downloadState: MediaDownloadState,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
    conversationId: String = ""
) {
    val context = LocalContext.current
    val colors = LocalMeroColors.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    var loadedBitmap by remember(message.id) {
        val inline = message.mediaData.takeIf { it.isNotBlank() }
            ?: message.thumbnailData.takeIf { it.isNotBlank() }
        mutableStateOf(inline?.let { MediaHelper.decodeDataUriBitmap(it)?.asImageBitmap() })
    }
    val hasRemoteSource = message.mediaUrl.isNotBlank() || message.mediaChunkCount > 0 || message.mediaStoragePath.isNotBlank()
    var isLoadingFull by remember(message.id) { mutableStateOf(hasRemoteSource) }
    var loadError by remember(message.id) { mutableStateOf(false) }

    LaunchedEffect(message.id, message.mediaUrl, message.mediaChunkCount) {
        if (hasRemoteSource) {
            isLoadingFull = true
            loadError = false
            val fileRes = MeroStorageMediaManager.resolvePlayableLocalFile(
                context = context,
                message = message,
                conversationIdHint = conversationId
            )
            val file = fileRes.getOrNull()
            if (file != null && file.exists()) {
                val bmp = MediaHelper.decodeUprightBitmap(file.readBytes())?.asImageBitmap()
                if (bmp != null) {
                    loadedBitmap = bmp
                } else {
                    loadError = loadedBitmap == null
                }
            } else {
                loadError = loadedBitmap == null
            }
            isLoadingFull = false
        }
    }

    val expiresAtMs = remember(message) { DisappearingMediaEvaluator.computeExpiresAtMs(message) }
    var countdownText by remember { mutableStateOf("") }
    if (expiresAtMs != null) {
        LaunchedEffect(expiresAtMs, isNepali) {
            while (true) {
                countdownText = DisappearingMediaPresets.formatRemainingCountdown(
                    expiresAtMs = expiresAtMs,
                    trustedNowMs = TrustedClock.currentTrustedTimeMs(),
                    isNepali = isNepali
                )
                delay(1000L)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = true)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black,
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(MeroSpacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MeroSpacing.sm)
                    ) {
                        Text(
                            text = if (isNepali) "HD फोटो" else "HD Photo",
                            style = MeroType.Heading.copy(color = Color.White)
                        )
                        if (countdownText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(MeroRadius.pill),
                                color = colors.primary
                            ) {
                                Text(
                                    text = countdownText,
                                    style = MeroType.Caption.copy(color = colors.onPrimary, fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = MeroSpacing.sm, vertical = MeroSpacing.xs)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(MeroSpacing.xs)) {
                        IconButton(
                            onClick = onDownload,
                            modifier = Modifier.size(48.dp).testTag("photo_download_button")
                        ) {
                            when (downloadState) {
                                is MediaDownloadState.Progress -> CircularProgressIndicator(
                                    progress = { downloadState.fraction },
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                else -> Icon(
                                    Icons.Default.Download,
                                    contentDescription = if (isNepali) "फोटो सेभ गर्नुहोस्" else "Save Photo",
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(48.dp).testTag("photo_close_button")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = if (isNepali) "बन्द गर्नुहोस्" else "Close",
                                tint = Color.White
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = nextScale
                                if (nextScale > 1.05f) {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                } else {
                                    offsetX = 0f
                                    offsetY = 0f
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        offsetX = 0f
                                        offsetY = 0f
                                    } else {
                                        scale = 2.2f
                                    }
                                }
                            )
                        }
                ) {
                    val bmp = loadedBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = message.text.ifBlank { "Shared photo" },
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offsetX,
                                    translationY = offsetY
                                )
                        )
                    } else if (loadError) {
                        Text(
                            text = if (isNepali) "फोटो लोड गर्न सकिएन।" else "Unable to load original photo.",
                            style = MeroType.Body.copy(color = Color.White)
                        )
                    }

                    if (isLoadingFull) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(36.dp))
                    }
                }

                when (downloadState) {
                    is MediaDownloadState.Saved -> {
                        Text(
                            text = if (isNepali) {
                                "✓ ${downloadState.folderLabel} मा सेभ भयो (${downloadState.fileName})"
                            } else {
                                "✓ Saved in ${downloadState.folderLabel} (${downloadState.fileName})"
                            },
                            style = MeroType.Caption.copy(color = colors.success),
                            modifier = Modifier.padding(top = MeroSpacing.xs)
                        )
                    }
                    is MediaDownloadState.Error -> {
                        Text(
                            text = if (isNepali) downloadState.messageNe else downloadState.messageEn,
                            style = MeroType.Caption.copy(color = colors.danger),
                            modifier = Modifier.padding(top = MeroSpacing.xs)
                        )
                    }
                    else -> Unit
                }
            }
        }
    }
}
