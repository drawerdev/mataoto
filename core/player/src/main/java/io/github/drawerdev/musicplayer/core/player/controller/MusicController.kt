package io.github.drawerdev.musicplayer.core.player.controller

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import io.github.drawerdev.musicplayer.core.player.service.MoriginalPlaybackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Connects to MoriginalPlaybackService and exposes playback state to the UI layer
 * through Kotlin StateFlows. Handles basic playback commands.
 */
class MusicController(
    private val context: Context,
    private val coroutineScope: CoroutineScope
) {
    private var mediaController: MediaController? = null

    // Playback States exposed to UI
    private val _playbackState = MutableStateFlow(Player.STATE_IDLE)
    val playbackState: StateFlow<Int> = _playbackState.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentMediaItem = MutableStateFlow<MediaItem?>(null)
    val currentMediaItem: StateFlow<MediaItem?> = _currentMediaItem.asStateFlow()

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    init {
        initializeController()
        startPositionUpdate()
    }

    private fun initializeController() {
        val sessionToken = SessionToken(
            context,
            ComponentName(context, MoriginalPlaybackService::class.java)
        )
        
        val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture.addListener({
            try {
                mediaController = controllerFuture.get()
                mediaController?.addListener(playerListener)
                updateStateWith(mediaController)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            super.onEvents(player, events)
            updateStateWith(player)
        }
    }

    private fun updateStateWith(player: Player?) {
        player ?: return
        _playbackState.value = player.playbackState
        _isPlaying.value = player.isPlaying
        _currentMediaItem.value = player.currentMediaItem
        _repeatMode.value = player.repeatMode
        _duration.value = player.duration.coerceAtLeast(0L)
        // 一時停止中でも位置を反映する（シーク直後に表示が固まるのを防ぐ）
        _currentPosition.value = player.currentPosition.coerceAtLeast(0L)
    }

    private fun startPositionUpdate() {
        coroutineScope.launch(Dispatchers.Main) {
            while (true) {
                mediaController?.let {
                    if (it.isPlaying) {
                        _currentPosition.value = it.currentPosition
                    }
                }
                delay(1000L) // Update progress every second
            }
        }
    }

    // --- Playback Commands ---

    fun play() {
        mediaController?.play()
    }

    fun pause() {
        mediaController?.pause()
    }

    fun skipToNext() {
        mediaController?.seekToNext()
    }

    fun skipToPrevious() {
        mediaController?.seekToPrevious()
    }

    fun toggleRepeatMode() {
        mediaController?.let { player ->
            val next = when (player.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
                Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
                else -> Player.REPEAT_MODE_OFF
            }
            player.repeatMode = next
        }
    }

    fun seekTo(positionMs: Long) {
        mediaController?.let {
            it.seekTo(positionMs)
            // 再生中でなくてもシークバーを即座に追従させる
            _currentPosition.value = it.currentPosition.coerceAtLeast(0L)
        }
    }

    fun setMediaItemsAndPlay(items: List<MediaItem>, startIndex: Int = 0) {
        mediaController?.let {
            it.setMediaItems(items, startIndex, 0L)
            it.prepare()
            it.play()
        }
    }

    fun release() {
        mediaController?.removeListener(playerListener)
        mediaController?.release()
        mediaController = null
    }
}
