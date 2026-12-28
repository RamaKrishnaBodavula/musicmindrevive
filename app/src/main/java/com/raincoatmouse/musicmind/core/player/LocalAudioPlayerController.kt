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
    private var pendingUris: List<Uri>? = null
    private var pendingAppend: Boolean = false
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

            override fun onMediaItemTransition(
                mediaItem: MediaItem?,
                reason: Int,
            ) {
                val controller = mediaController ?: return
                val idx = controller.currentMediaItemIndex
                _state.update { current ->
                    val nextTrack =
                        current.queue.getOrNull(idx)
                            ?: mediaItem?.localConfiguration?.uri?.toString()?.let { uriStr ->
                                current.queue.firstOrNull { it.uriString == uriStr }
                            }
                            ?: current.currentTrack
                    current.copy(
                        currentQueueIndex = if (idx in current.queue.indices) idx else current.currentQueueIndex,
                        currentTrack = nextTrack,
                        positionMs = 0L,
                        durationMs = controller.duration.takeIf { it > 0L } ?: (nextTrack?.durationMs ?: 0L),
                        errorMessage = null,
                    )
                }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                _state.update { it.copy(isShuffleEnabled = shuffleModeEnabled) }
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
                    _state.update { it.copy(isShuffleEnabled = controller.shuffleModeEnabled) }
                    pendingUris?.let { uris ->
                        val append = pendingAppend
                        pendingUris = null
                        pendingAppend = false
                        loadWithController(controller, uris, append)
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

    fun loadLocalUri(uri: Uri) = loadLocalUris(listOf(uri), append = false)

    fun loadLocalUris(
        uris: List<Uri>,
        append: Boolean = false,
    ) {
        if (uris.isEmpty()) return
        val controller = mediaController
        if (controller != null) {
            loadWithController(controller, uris, append)
        } else {
            pendingUris = uris
            pendingAppend = append
            if (controllerFuture == null) connectController()
        }
    }

    private fun loadWithController(
        controller: MediaController,
        uris: List<Uri>,
        append: Boolean,
    ) {
        scope.launch {
            val newTracks = withContext(Dispatchers.IO) { uris.map { extractMetadata(it) } }
            val newItems = newTracks.zip(uris).map { (track, uri) -> buildMediaItem(track, uri) }

            if (append && _state.value.queue.isNotEmpty()) {
                val updatedQueue = _state.value.queue + newTracks
                controller.addMediaItems(newItems)
                _state.update { it.copy(queue = updatedQueue, errorMessage = null) }
                if (!controller.isPlaying && controller.playbackState == Player.STATE_IDLE) {
                    controller.prepare()
                    controller.playWhenReady = true
                }
            } else {
                val first = newTracks.first()
                _state.update {
                    it.copy(
                        queue = newTracks,
                        currentQueueIndex = 0,
                        currentTrack = first,
                        positionMs = 0L,
                        durationMs = first.durationMs,
                        errorMessage = null,
                    )
                }
                controller.setMediaItems(newItems, 0, 0L)
                controller.prepare()
                controller.playWhenReady = true
            }
        }
    }

    private fun buildMediaItem(
        track: LocalTrack,
        uri: Uri,
    ): MediaItem {
        val metadataBuilder =
            MediaMetadata
                .Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setAlbumTitle(track.album)
        track.embeddedArtworkBytes?.let { bytes ->
            metadataBuilder.setArtworkData(bytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
        }
        return MediaItem
            .Builder()
            .setUri(uri)
            .setMediaMetadata(metadataBuilder.build())
            .build()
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

    fun skipNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        }
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3_000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            controller.seekTo(0L)
        }
    }

    fun playQueueIndex(index: Int) {
        val controller = mediaController ?: return
        val q = _state.value.queue
        if (index !in q.indices) return
        controller.seekToDefaultPosition(index)
        controller.prepare()
        controller.play()
        _state.update {
            it.copy(
                currentQueueIndex = index,
                currentTrack = q[index],
                isPlaying = true,
                positionMs = 0L,
                durationMs = q[index].durationMs,
                errorMessage = null,
            )
        }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        val next = !controller.shuffleModeEnabled
        controller.shuffleModeEnabled = next
        _state.update { it.copy(isShuffleEnabled = next) }
    }

    fun moveQueueItem(
        fromIndex: Int,
        toIndex: Int,
    ) {
        val controller = mediaController ?: return
        val currentQueue = _state.value.queue
        if (fromIndex !in currentQueue.indices || toIndex !in currentQueue.indices || fromIndex == toIndex) return
        val mutable = currentQueue.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        controller.moveMediaItem(fromIndex, toIndex)
        val newCurrentIdx =
            when (val cur = _state.value.currentQueueIndex) {
                fromIndex -> toIndex
                in (fromIndex + 1)..toIndex -> cur - 1
                in toIndex until fromIndex -> cur + 1
                else -> cur
            }
        _state.update { it.copy(queue = mutable, currentQueueIndex = newCurrentIdx) }
    }

    fun removeQueueItem(index: Int) {
        val controller = mediaController ?: return
        val currentQueue = _state.value.queue
        if (index !in currentQueue.indices) return
        val mutable = currentQueue.toMutableList()
        mutable.removeAt(index)
        controller.removeMediaItem(index)
        val newIdx =
            when {
                mutable.isEmpty() -> -1
                index < _state.value.currentQueueIndex -> _state.value.currentQueueIndex - 1
                index == _state.value.currentQueueIndex -> _state.value.currentQueueIndex.coerceAtMost(mutable.lastIndex)
                else -> _state.value.currentQueueIndex
            }
        _state.update {
            it.copy(
                queue = mutable,
                currentQueueIndex = newIdx,
                currentTrack = mutable.getOrNull(newIdx),
            )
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
