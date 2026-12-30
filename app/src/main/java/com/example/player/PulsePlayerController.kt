package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.RepeatMode
import com.example.data.model.SleepTimerState
import com.example.data.model.Track
import com.google.common.util.concurrent.ListenableFuture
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
import java.io.File

data class PlaybackUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerState: SleepTimerState = SleepTimerState.Off,
    val isPlayingFromOfflineFile: Boolean = false,
    val playbackError: String? = null,
)

class PulsePlayerController(
    private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var positionTickerJob: Job? = null
    private var sleepTimerJob: Job? = null

    private var queueTracks: List<Track> = emptyList()
    private var offlinePlaybackFlags: Map<String, Boolean> = emptyMap()
    private var pendingPlayRequest: Pair<List<Track>, Int>? = null
    private var ignoreNextEndOfTrackTransition = false

    var onTrackStarted: ((Track) -> Unit)? = null
    var onSleepTimerCompleted: (() -> Unit)? = null

    private val _playbackState = MutableStateFlow(PlaybackUiState())
    val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncStateFromPlayer()
            if (isPlaying) startPositionTicker() else stopPositionTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED && _playbackState.value.sleepTimerState is SleepTimerState.EndOfTrack) {
                completeSleepTimer()
            }
            syncStateFromPlayer()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (_playbackState.value.sleepTimerState is SleepTimerState.EndOfTrack &&
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
            ) {
                if (ignoreNextEndOfTrackTransition) {
                    ignoreNextEndOfTrackTransition = false
                } else {
                    mediaController?.pause()
                    completeSleepTimer()
                    syncStateFromPlayer()
                    return
                }
            }
            syncStateFromPlayer()
            val current = _playbackState.value.currentTrack
            if (current != null) {
                onTrackStarted?.invoke(current)
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncStateFromPlayer()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncStateFromPlayer()
        }

        override fun onPlayerError(error: PlaybackException) {
            _playbackState.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    playbackError = "Playback interrupted: ${error.localizedMessage ?: "Check connection or play an offline track"}"
                )
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, PulsePlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { controller ->
                    mediaController = controller
                    controller.addListener(playerListener)
                    controller.setPlaybackSpeed(_playbackState.value.playbackSpeed)
                    pendingPlayRequest?.let { (tracks, index) ->
                        pendingPlayRequest = null
                        executePlayQueue(controller, tracks, index)
                    } ?: syncStateFromPlayer()
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun playQueue(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val controller = mediaController
        if (controller == null) {
            pendingPlayRequest = tracks to safeIndex
            connect()
            return
        }
        executePlayQueue(controller, tracks, safeIndex)
    }

    private fun executePlayQueue(controller: MediaController, tracks: List<Track>, startIndex: Int) {
        queueTracks = tracks
        val flags = mutableMapOf<String, Boolean>()
        val mediaItems = tracks.map { track ->
            val localFile = track.localAudioPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
            val isOffline = localFile != null
            flags[track.id] = isOffline
            buildMediaItem(track, localFile)
        }
        offlinePlaybackFlags = flags

        _playbackState.update {
            it.copy(
                queue = tracks,
                currentIndex = startIndex,
                currentTrack = tracks[startIndex],
                isPlayingFromOfflineFile = flags[tracks[startIndex].id] == true,
                playbackError = null,
                positionMs = 0L,
                durationMs = tracks[startIndex].durationSeconds * 1000L,
            )
        }

        controller.setMediaItems(mediaItems, startIndex, 0L)
        controller.setPlaybackSpeed(_playbackState.value.playbackSpeed)
        controller.prepare()
        controller.play()
        onTrackStarted?.invoke(tracks[startIndex])
        startPositionTicker()
    }

    fun playTrackAtQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index in queueTracks.indices) {
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    fun addTrackToQueue(track: Track) {
        val controller = mediaController
        if (controller == null || queueTracks.isEmpty()) {
            playQueue(listOf(track), 0)
            return
        }
        val localFile = track.localAudioPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
        val isOffline = localFile != null
        queueTracks = queueTracks + track
        offlinePlaybackFlags = offlinePlaybackFlags + (track.id to isOffline)
        controller.addMediaItem(buildMediaItem(track, localFile))
        syncStateFromPlayer()
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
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
        val bounded = positionMs.coerceAtLeast(0L)
        controller.seekTo(bounded)
        _playbackState.update { it.copy(positionMs = bounded) }
    }

    fun skipNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
            controller.play()
        }
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3500L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
            controller.play()
        } else {
            controller.seekTo(0L)
        }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
        syncStateFromPlayer()
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncStateFromPlayer()
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        mediaController?.setPlaybackSpeed(clamped)
        _playbackState.update { it.copy(playbackSpeed = clamped) }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _playbackState.update { it.copy(sleepTimerState = SleepTimerState.Off) }
            return
        }
        val totalSeconds = minutes * 60
        _playbackState.update { it.copy(sleepTimerState = SleepTimerState.Countdown(totalSeconds)) }
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (isActive && remaining > 0) {
                delay(1_000L)
                remaining -= 1
                _playbackState.update { it.copy(sleepTimerState = SleepTimerState.Countdown(remaining)) }
            }
            if (isActive) {
                mediaController?.pause()
                completeSleepTimer()
            }
        }
    }

    fun setSleepTimerEndOfTrack() {
        sleepTimerJob?.cancel()
        ignoreNextEndOfTrackTransition = false
        _playbackState.update { it.copy(sleepTimerState = SleepTimerState.EndOfTrack) }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _playbackState.update { it.copy(sleepTimerState = SleepTimerState.Off) }
    }

    private fun completeSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _playbackState.update { it.copy(sleepTimerState = SleepTimerState.Off) }
        onSleepTimerCompleted?.invoke()
    }

    fun clearError() {
        _playbackState.update { it.copy(playbackError = null) }
    }

    private fun buildMediaItem(track: Track, localFile: File?): MediaItem {
        val uri = if (localFile != null) {
            Uri.fromFile(localFile)
        } else {
            Uri.parse(track.streamUrl)
        }
        val artworkUri = track.localArtworkPath
            ?.let { File(it) }
            ?.takeIf { it.exists() }
            ?.let { Uri.fromFile(it) }
            ?: track.remoteArtworkUrl?.let { Uri.parse(it) }

        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artistName)
            .setAlbumTitle(track.albumName)
            .setGenre(track.language)
            .apply { if (artworkUri != null) setArtworkUri(artworkUri) }
            .build()

        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun syncStateFromPlayer() {
        val controller = mediaController ?: return
        val index = controller.currentMediaItemIndex
        val currentTrack = queueTracks.getOrNull(index)
        val duration = controller.duration.takeIf { it > 0L }
            ?: ((currentTrack?.durationSeconds ?: 0) * 1000L)
        val position = controller.currentPosition.coerceAtLeast(0L)

        val mappedRepeat = when (controller.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            else -> RepeatMode.OFF
        }

        _playbackState.update { state ->
            state.copy(
                currentTrack = currentTrack ?: state.currentTrack,
                queue = queueTracks,
                currentIndex = index,
                isPlaying = controller.isPlaying,
                isBuffering = controller.playbackState == Player.STATE_BUFFERING,
                positionMs = position,
                durationMs = duration,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = mappedRepeat,
                isPlayingFromOfflineFile = currentTrack?.let { offlinePlaybackFlags[it.id] == true } ?: false,
            )
        }
    }

    private fun startPositionTicker() {
        if (positionTickerJob?.isActive == true) return
        positionTickerJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val duration = controller.duration.takeIf { it > 0L }
                        ?: ((_playbackState.value.currentTrack?.durationSeconds ?: 0) * 1000L)
                    _playbackState.update {
                        it.copy(
                            positionMs = controller.currentPosition.coerceAtLeast(0L),
                            durationMs = duration,
                        )
                    }
                }
                delay(400L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }
}
