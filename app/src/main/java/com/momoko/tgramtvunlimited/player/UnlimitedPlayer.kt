package com.momoko.tgramtvunlimited.player

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class UnlimitedPlayer(private val context: Context) : Player.Listener {
    
    companion object {
        @Volatile
        private var instance: UnlimitedPlayer? = null
        
        fun getInstance(context: Context): UnlimitedPlayer {
            return instance ?: synchronized(this) {
                instance ?: UnlimitedPlayer(context).also { instance = it }
            }
        }
    }

    private var exoPlayer: ExoPlayer? = null
    
    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val playbackState: StateFlow<PlaybackState> = _playbackState
    
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _currentMediaItem = MutableStateFlow<MediaItemData?>(null)
    val currentMediaItem: StateFlow<MediaItemData?> = _currentMediaItem

    private val _position = MutableStateFlow(0L)
    val position: StateFlow<Long> = _position

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration

    fun initialize() {
        if (exoPlayer == null) {
            exoPlayer = ExoPlayer.Builder(context).build()
            exoPlayer?.addListener(this)
        }
    }

    fun playMedia(url: String, title: String = "媒体") {
        initialize()
        val mediaItem = MediaItem.fromUri(url)
        _currentMediaItem.value = MediaItemData(url, title)
        exoPlayer?.setMediaItem(mediaItem)
        exoPlayer?.prepare()
        exoPlayer?.play()
    }

    fun play() {
        exoPlayer?.play()
    }

    fun pause() {
        exoPlayer?.pause()
    }

    fun seekTo(position: Long) {
        exoPlayer?.seekTo(position.coerceIn(0L, _duration.value))
    }

    fun seekForward(ms: Long) {
        val newPosition = (_position.value + ms).coerceAtMost(_duration.value)
        seekTo(newPosition)
    }

    fun seekBackward(ms: Long) {
        val newPosition = (_position.value - ms).coerceAtLeast(0L)
        seekTo(newPosition)
    }

    fun setPlaybackSpeed(speed: Float) {
        exoPlayer?.setPlaybackSpeed(speed)
    }

    fun getPlayer(): ExoPlayer? = exoPlayer

    fun release() {
        exoPlayer?.removeListener(this)
        exoPlayer?.release()
        exoPlayer = null
    }

    // 🎬 核心：无限播放 - 播放完成自动循环
    override fun onPlaybackStateChanged(state: Int) {
        when (state) {
            Player.STATE_ENDED -> {
                exoPlayer?.seekTo(0)
                exoPlayer?.play()
            }
            Player.STATE_READY -> {
                _playbackState.value = PlaybackState.Ready
                _duration.value = exoPlayer?.duration ?: 0L
            }
            Player.STATE_BUFFERING -> {
                _playbackState.value = PlaybackState.Buffering
            }
        }
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        _isPlaying.value = isPlaying
        if (isPlaying) {
            _playbackState.value = PlaybackState.Playing
        }
    }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int
    ) {
        _position.value = newPosition.positionMs
    }
}

sealed class PlaybackState {
    data object Idle : PlaybackState()
    data object Buffering : PlaybackState()
    data object Ready : PlaybackState()
    data object Playing : PlaybackState()
    data object Paused : PlaybackState()
    data object Ended : PlaybackState()
    data class Error(val exception: Exception) : PlaybackState()
}

data class MediaItemData(
    val url: String,
    val title: String
)
