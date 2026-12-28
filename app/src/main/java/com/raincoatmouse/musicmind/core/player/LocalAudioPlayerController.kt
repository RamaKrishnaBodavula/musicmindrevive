package com.raincoatmouse.musicmind.core.player

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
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
 * Wraps Media3 ExoPlayer for solo local-file vinyl playback.
 * Uses Storage Access Framework URIs so no broad media permissions are required on Android 13+.
 */
class LocalAudioPlayerController(
    private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(VinylPlayerState())
    val state: StateFlow<VinylPlayerState> = _state.asStateFlow()

    private val playerListener =
        object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) startProgressLoop() else stopProgressLoop()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val dur = exoPlayer.duration.coerceAtLeast(0L)
                    _state.update { it.copy(durationMs = dur, errorMessage = null) }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.update {
                    it.copy(
                        isPlaying = false,
                        errorMessage = error.localizedMessage ?: "Couldn't play this audio file.",
                    )
                }
            }
        }

    private val exoPlayer: ExoPlayer by lazy {
        ExoPlayer.Builder(context.applicationContext).build().apply {
            addListener(playerListener)
        }
    }

    fun loadLocalUri(uri: Uri) {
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
            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    fun togglePlayPause() {
        if (_state.value.currentTrack == null) return
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (exoPlayer.playbackState == Player.STATE_ENDED) {
                exoPlayer.seekTo(0L)
            }
            exoPlayer.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        exoPlayer.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun skipRelative(deltaMs: Long) {
        val target =
            (exoPlayer.currentPosition + deltaMs)
                .coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        seekTo(target)
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob =
            scope.launch {
                while (isActive) {
                    _state.update {
                        it.copy(
                            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                            durationMs = exoPlayer.duration.takeIf { d -> d > 0L } ?: it.durationMs,
                        )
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
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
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
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()

    fun release() {
        stopProgressLoop()
        exoPlayer.removeListener(playerListener)
        exoPlayer.release()
    }
}
