package com.raincoatmouse.musicmind.core.player

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.raincoatmouse.musicmind.domain.model.LocalTrack
import com.raincoatmouse.musicmind.domain.model.VinylPlayerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Connects to [PlaybackService] via Media3 [MediaController] so playback runs in the
 * background with full system notification, lock-screen, and headset controls.
 * Also coordinates the procedural [VinylCracklePlayer] texture loop.
 */
class LocalAudioPlayerController(
    private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressJob: Job? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var pendingUri: Uri? = null
    private var crackleEnabled: Boolean = false
    private val cracklePlayer = VinylCracklePlayer()

    private val _state = MutableStateFlow(VinylPlayerState())
    val state: StateFlow<VinylPlayerState> = _state.asStateFlow()

    private val playerListener =
        object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                cracklePlayer.setActive(isPlaying && crackleEnabled)
                if (isPlaying) startProgressLoop() else stopProgressLoop()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val controller = mediaController ?: return
                if (playbackState == Player.STATE_READY) {
                    val dur = controller.duration.coerceAtLeast(0L)
                    _state.update { it.copy(durationMs = dur, errorMessage = null) }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                cracklePlayer.setActive(false)
                val friendly =
                    if (
                        error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_NO_PERMISSION ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED
                    ) {
                        "File access expired — tap Load file to play again."
                    } else {
                        error.localizedMessage ?: "Couldn't play this audio file."
                    }
                _state.update {
                    it.copy(
                        isPlaying = false,
                        errorMessage = friendly,
                    )
                }
            }
        }

    init {
        connectController()
    }

    private fun connectController() {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { controller ->
                    mediaController = controller
                    controller.addListener(playerListener)
                    pendingUri?.let { uri ->
                        pendingUri = null
                        playWithController(controller, uri)
                    }
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun setCrackleEnabled(enabled: Boolean) {
        crackleEnabled = enabled
        cracklePlayer.setActive(_state.value.isPlaying && crackleEnabled)
    }

    fun loadLocalUri(uri: Uri) {
        val controller = mediaController
        if (controller != null) {
            playWithController(controller, uri)
        } else {
            pendingUri = uri
            if (controllerFuture == null) connectController()
        }
    }

    private fun playWithController(
        controller: MediaController,
        uri: Uri,
    ) {
        scope.launch {
            val track = withContext(Dispatchers.IO) { extractMetadata(uri) }
            _state.update {
                it.copy(
                    currentTrack = track,
                    positionMs = 0L,
                    durationMs = track.durationMs,
                    errorMessage = null,
                )
            }

            val metadataBuilder =
                MediaMetadata
                    .Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setAlbumTitle(track.album)
            track.embeddedArtworkBytes?.let { bytes ->
                metadataBuilder.setArtworkData(bytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
            }

            val item =
                MediaItem
                    .Builder()
                    .setUri(uri)
                    .setMediaMetadata(metadataBuilder.build())
                    .build()

            controller.setMediaItem(item)
            controller.prepare()
            controller.playWhenReady = true
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (_state.value.currentTrack == null) return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0L)
            }
            controller.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        controller.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun skipRelative(deltaMs: Long) {
        val controller = mediaController ?: return
        val target =
            (controller.currentPosition + deltaMs)
                .coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        seekTo(target)
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob =
            scope.launch {
                while (isActive) {
                    val controller = mediaController
                    if (controller != null) {
                        _state.update {
                            it.copy(
                                positionMs = controller.currentPosition.coerceAtLeast(0L),
                                durationMs = controller.duration.takeIf { d -> d > 0L } ?: it.durationMs,
                            )
                        }
                    }
                    delay(250L)
                }
            }
    }

    private fun stopProgressLoop() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun extractMetadata(uri: Uri): LocalTrack {
        val retriever = MediaMetadataRetriever()
        var title: String? = null
        var artist: String? = null
        var album: String? = null
        var durationMs = 0L
        var artBytes: ByteArray? = null

        runCatching {
            retriever.setDataSource(context, uri)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            durationMs =
                retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
            artBytes = retriever.embeddedPicture
        }
        runCatching { retriever.release() }

        val fallbackName =
            queryDisplayName(uri)
                ?.substringBeforeLast('.')
                ?.takeIf { it.isNotBlank() }
                ?: "Local Record"

        return LocalTrack(
            uriString = uri.toString(),
            title = title?.takeIf { it.isNotBlank() } ?: fallbackName,
            artist = artist?.takeIf { it.isNotBlank() } ?: "Unknown Artist",
            album = album?.takeIf { it.isNotBlank() } ?: "Local File",
            durationMs = durationMs,
            embeddedArtworkBytes = artBytes,
        )
    }

    private fun queryDisplayName(uri: Uri): String? =
        runCatching {
            context.contentResolver
                .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()

    fun release() {
        stopProgressLoop()
        cracklePlayer.stop()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }
}
