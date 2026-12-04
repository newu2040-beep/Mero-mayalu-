package com.example.core.media

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionToken
import com.example.core.domain.ChatMessage
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MeroMediaPlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}

data class AudioPlaybackUiState(
    val activeMessageId: String? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null
)

class MeroAudioPlayerController(private val context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(AudioPlaybackUiState())
    val state: StateFlow<AudioPlaybackUiState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var activePlayer: Player? = null
    private var localFallbackPlayer: ExoPlayer? = null
    private var progressJob: Job? = null
    private var loadJob: Job? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updateSnapshotFromPlayer()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val player = activePlayer
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    _state.value = _state.value.copy(isBuffering = true, errorMessage = null)
                }
                Player.STATE_READY -> {
                    updateSnapshotFromPlayer()
                }
                Player.STATE_ENDED -> {
                    player?.seekTo(0L)
                    player?.pause()
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        isBuffering = false,
                        positionMs = 0L
                    )
                }
                else -> Unit
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.value = _state.value.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = error.localizedMessage ?: "Audio playback error"
            )
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        if (android.os.Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
        runCatching {
            val token = SessionToken(appContext, ComponentName(appContext, MeroMediaPlaybackService::class.java))
            val future = MediaController.Builder(appContext, token).buildAsync()
            controllerFuture = future
            future.addListener(
                {
                    runCatching {
                        val ctrl = future.get()
                        attachPlayer(ctrl)
                    }
                },
                MoreExecutors.directExecutor()
            )
        }
    }

    private fun attachPlayer(player: Player) {
        if (activePlayer === player) return
        activePlayer?.removeListener(playerListener)
        activePlayer = player
        player.addListener(playerListener)
        startProgressTicker()
    }

    private fun ensurePlayer(): Player {
        activePlayer?.let { return it }
        val fallback = localFallbackPlayer ?: ExoPlayer.Builder(appContext)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
            .also { localFallbackPlayer = it }
        attachPlayer(fallback)
        return fallback
    }

    fun togglePlayPause(message: ChatMessage, title: String = "Voice Note") {
        val current = _state.value
        val player = ensurePlayer()
        if (current.activeMessageId == message.id) {
            if (player.isPlaying) {
                player.pause()
            } else {
                if (player.playbackState == Player.STATE_ENDED) {
                    player.seekTo(0L)
                }
                player.play()
            }
            updateSnapshotFromPlayer()
            return
        }

        loadJob?.cancel()
        val expectedDuration = if (message.mediaDurationMs > 0L) {
            message.mediaDurationMs
        } else {
            message.audioDurationSec.coerceAtLeast(1) * 1000L
        }
        _state.value = AudioPlaybackUiState(
            activeMessageId = message.id,
            isPlaying = false,
            isBuffering = true,
            positionMs = 0L,
            durationMs = expectedDuration,
            playbackSpeed = current.playbackSpeed,
            errorMessage = null
        )

        loadJob = scope.launch {
            val playableUri = resolveAudioUri(message)
            if (playableUri == null) {
                _state.value = _state.value.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "Audio unavailable"
                )
                return@launch
            }
            val item = MediaItem.Builder()
                .setUri(playableUri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(title)
                        .setArtist("Mero Mayalu")
                        .build()
                )
                .build()
            player.setMediaItem(item)
            player.setPlaybackSpeed(_state.value.playbackSpeed)
            player.prepare()
            player.play()
            updateSnapshotFromPlayer()
        }
    }

    fun seekTo(messageId: String, positionMs: Long) {
        if (_state.value.activeMessageId != messageId) return
        val player = activePlayer ?: return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        player.seekTo(clamped)
        _state.value = _state.value.copy(positionMs = clamped)
    }

    fun cyclePlaybackSpeed(): Float {
        val speeds = listOf(1.0f, 1.5f, 2.0f, 0.5f)
        val current = _state.value.playbackSpeed
        val idx = speeds.indexOfFirst { kotlin.math.abs(it - current) < 0.05f }
        val next = speeds[(idx + 1) % speeds.size]
        setPlaybackSpeed(next)
        return next
    }

    fun setPlaybackSpeed(speed: Float) {
        val clean = speed.coerceIn(0.5f, 2.0f)
        activePlayer?.setPlaybackSpeed(clean)
        _state.value = _state.value.copy(playbackSpeed = clean)
    }

    fun stop() {
        loadJob?.cancel()
        activePlayer?.pause()
        activePlayer?.seekTo(0L)
        _state.value = AudioPlaybackUiState(playbackSpeed = _state.value.playbackSpeed)
    }

    fun disconnectController(keepServicePlaying: Boolean = true) {
        progressJob?.cancel()
        loadJob?.cancel()
        if (!keepServicePlaying) {
            runCatching { activePlayer?.stop() }
        }
        activePlayer?.removeListener(playerListener)
        activePlayer = null
        controllerFuture?.let { future ->
            runCatching { MediaController.releaseFuture(future) }
        }
        controllerFuture = null
        localFallbackPlayer?.release()
        localFallbackPlayer = null
    }

    private suspend fun resolveAudioUri(message: ChatMessage): Uri? = withContext(Dispatchers.IO) {
        MeroStorageMediaManager.findCachedMediaFile(appContext, message.id)?.let {
            return@withContext Uri.fromFile(it)
        }
        if (message.mediaUrl.startsWith("http://") || message.mediaUrl.startsWith("https://")) {
            return@withContext Uri.parse(message.mediaUrl)
        }
        if (message.mediaChunkCount > 0 || message.mediaUrl.startsWith("firestore-chunks://") || message.mediaStoragePath.isNotBlank()) {
            val resolved = MeroStorageMediaManager.resolvePlayableLocalFile(appContext, message).getOrNull()
            if (resolved != null) return@withContext Uri.fromFile(resolved)
        }
        val cleanB64 = message.mediaData.substringAfter("base64,", message.mediaData)
        if (cleanB64.isBlank()) return@withContext null
        runCatching {
            val bytes = Base64.decode(cleanB64, Base64.DEFAULT)
            val file = File(MeroStorageMediaManager.cacheDir(appContext), "${message.id}_media.m4a")
            if (!file.exists() || file.length() == 0L) {
                file.writeBytes(bytes)
            }
            Uri.fromFile(file)
        }.getOrNull()
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val p = activePlayer
                if (p != null && (p.isPlaying || p.playbackState == Player.STATE_BUFFERING)) {
                    updateSnapshotFromPlayer()
                }
                delay(120L)
            }
        }
    }

    private fun updateSnapshotFromPlayer() {
        val p = activePlayer ?: return
        val realDur = p.duration.takeIf { it != C.TIME_UNSET && it > 0L }
            ?: _state.value.durationMs
        _state.value = _state.value.copy(
            isPlaying = p.isPlaying,
            isBuffering = p.playbackState == Player.STATE_BUFFERING,
            positionMs = p.currentPosition.coerceAtLeast(0L),
            durationMs = realDur.coerceAtLeast(0L)
        )
    }
}
