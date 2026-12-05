package io.github.drawerdev.musicplayer.core.player.service

import android.widget.Toast
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import io.github.drawerdev.musicplayer.core.player.audio.AudioOutputs
import io.github.drawerdev.musicplayer.core.player.effect.AudioEffectManager
import io.github.drawerdev.musicplayer.core.player.data.SettingsRepository
import io.github.drawerdev.musicplayer.core.player.repository.LocalMediaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Locale

/**
 * The core background service for music playback.
 * It holds the ExoPlayer instance and broadcasts playback state to the system via MediaLibrarySession.
 */
class MoriginalPlaybackService : MediaLibraryService() {

    private var mediaLibrarySession: MediaLibrarySession? = null
    private var player: ExoPlayer? = null
    private var audioEffectManager: AudioEffectManager? = null
    private var boundAudioSessionId: Int = 0
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var mediaRepository: LocalMediaRepository

    // 設定の最新値（再生コマンドの判定やトーストの言語に使う）
    private var headphonesOnly = false
    private var language = ""
    private var sleepJob: Job? = null
    private var sleepAtEndOfTrack = false

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        mediaRepository = LocalMediaRepository(this)

        // Initialize the ExoPlayer instance with AudioAttributes for proper focus management
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                    .build(),
                true // handleAudioFocus = true
            )
            // イヤホンが抜けたら一時停止する（既定は無効で、抜くとスピーカーから鳴り続ける）
            .setHandleAudioBecomingNoisy(true)
            .build()

        // Initialize AudioEffectManager
        audioEffectManager = AudioEffectManager()

        // audioSessionId は生成直後に 0（未確定）のことがある。
        // ここで一度きり判定すると、その場合そのプロセスの間ずっとEQが無効になるため、
        // 再生状態が動くたびに張り直しを試みる。
        player?.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                bindEqualizerToCurrentSession()
                // キューの最後まで再生し終えたら、「曲の終わりで止める」は役目を終えている
                if (playbackState == Player.STATE_ENDED && sleepAtEndOfTrack) clearSleepTimer()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                bindEqualizerToCurrentSession()
                if (!isPlaying) saveResumePoint()
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) saveResumeQueue()
            }

            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                // 「今の曲の終わりで止める」: 曲が自動で次へ移った瞬間に止め、次の曲の頭に戻しておく。
                // ExoPlayer の pauseAtEndOfMediaItems は曲の終わりを読み込んだ時点で止まるため、
                // 曲の終わり近くへシークするとすぐ止まってしまい使えない。
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && sleepAtEndOfTrack) {
                    player?.let { p ->
                        p.pause()
                        p.seekTo(p.currentMediaItemIndex, 0L)
                    }
                    clearSleepTimer()
                }
                saveResumePoint()
            }
        })
        bindEqualizerToCurrentSession()
        setupEqObservation()
        setupSettingsObservation()
        setupSleepTimer()
        startPeriodicResumeSave()
        registerOutputWatcher()

        // Initialize the MediaSession, binding it to the player
        val sessionActivityPendingIntent = packageManager.getLaunchIntentForPackage(packageName)?.let { launchIntent ->
            android.app.PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        val builder = MediaLibrarySession.Builder(this, player!!, LibrarySessionCallback())
        if (sessionActivityPendingIntent != null) {
            builder.setSessionActivity(sessionActivityPendingIntent)
        }
        mediaLibrarySession = builder.build()

        restoreLastQueue()
    }

    /** 現在の audioSessionId にイコライザーを結び付け、保存済み設定を即時反映する。 */
    private fun bindEqualizerToCurrentSession() {
        val sessionId = player?.audioSessionId ?: 0
        if (sessionId == 0 || sessionId == boundAudioSessionId) return

        boundAudioSessionId = sessionId
        audioEffectManager?.initEqualizer(sessionId)

        serviceScope.launch {
            applyEqSettings(
                settingsRepository.isEqEnabled().first(),
                settingsRepository.getEqPreset().first(),
                settingsRepository.getEqCustomBandLevels().first()
            )
        }
    }

    private fun setupEqObservation() {
        serviceScope.launch {
            combine(
                settingsRepository.isEqEnabled(),
                settingsRepository.getEqPreset(),
                settingsRepository.getEqCustomBandLevels()
            ) { enabled: Boolean, preset: Int, customLevels: String ->
                Triple(enabled, preset, customLevels)
            }.collect { values ->
                val (enabled, preset, customLevels) = values
                applyEqSettings(enabled, preset, customLevels)
            }
        }
    }

    private fun applyEqSettings(enabled: Boolean, preset: Int, customLevels: String) {
        val manager = audioEffectManager ?: return
        manager.setEnabled(enabled)
        if (!enabled) return

        if (preset >= 0) {
            manager.usePreset(preset.toShort())
        } else {
            // Custom mode: apply band levels from JSON
            try {
                if (customLevels.isNotEmpty()) {
                    val json = JSONObject(customLevels)
                    for (i in 0 until manager.getNumberOfBands()) {
                        if (json.has(i.toString())) {
                            val level = json.getInt(i.toString())
                            manager.setBandLevel(i.toShort(), level.toShort())
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun setupSettingsObservation() {
        serviceScope.launch {
            settingsRepository.getHeadphonesOnly().collect { headphonesOnly = it }
        }
        serviceScope.launch {
            settingsRepository.getLanguage().collect { language = it }
        }
    }

    // --- 前回の続きから再生 ---

    private fun saveResumeQueue() {
        val p = player ?: return
        val ids = (0 until p.mediaItemCount).joinToString(",") { p.getMediaItemAt(it).mediaId }
        serviceScope.launch { settingsRepository.saveResumeQueueIds(ids) }
    }

    private fun saveResumePoint() {
        val p = player ?: return
        if (p.mediaItemCount == 0) return
        val index = p.currentMediaItemIndex
        val position = p.currentPosition.coerceAtLeast(0L)
        serviceScope.launch { settingsRepository.saveResumePoint(index, position) }
    }

    /** 再生中は 15 秒ごとに位置を保存する（電源が落ちても大きく巻き戻らないように）。 */
    private fun startPeriodicResumeSave() {
        serviceScope.launch {
            while (isActive) {
                delay(15_000L)
                if (player?.isPlaying == true) saveResumePoint()
            }
        }
    }

    /** 保存済みのキューを MediaItem に戻す。曲が消えていれば飛ばし、何も残らなければ null。 */
    private suspend fun loadResumeItems(): MediaSession.MediaItemsWithStartPosition? {
        val ids = settingsRepository.getResumeQueueIds().first().split(",").filter { it.isNotBlank() }
        if (ids.isEmpty()) return null
        val savedIndex = settingsRepository.getResumeIndex().first()
        val savedPosition = settingsRepository.getResumePositionMs().first()

        val items = try {
            mediaRepository.getAudioFilesByIds(ids)
        } catch (e: SecurityException) {
            // ストレージ権限がまだ無い
            emptyList()
        }
        if (items.isEmpty()) return null

        val targetId = ids.getOrNull(savedIndex)
        val index = items.indexOfFirst { it.mediaId == targetId }
        return if (index >= 0) {
            MediaSession.MediaItemsWithStartPosition(items, index, savedPosition)
        } else {
            MediaSession.MediaItemsWithStartPosition(items, 0, 0L)
        }
    }

    /** サービス起動時、前回のキューを一時停止のまま読み込んでおく。 */
    private fun restoreLastQueue() {
        serviceScope.launch {
            if (!settingsRepository.getResumeEnabled().first()) return@launch
            val resume = loadResumeItems() ?: return@launch
            val p = player ?: return@launch
            // 読み込み中にユーザーが別の曲を選んでいたら、そちらを優先する
            if (p.mediaItemCount > 0) return@launch
            p.setMediaItems(resume.mediaItems, resume.startIndex, resume.startPositionMs)
            p.prepare()
        }
    }

    // --- スリープタイマー ---

    private fun setupSleepTimer() {
        serviceScope.launch {
            combine(
                settingsRepository.getSleepTimerEndAt(),
                settingsRepository.getSleepTimerEndOfTrack()
            ) { endAt, endOfTrack -> endAt to endOfTrack }
                .collect { (endAt, endOfTrack) ->
                    sleepJob?.cancel()
                    sleepAtEndOfTrack = endOfTrack
                    if (endAt > 0L) {
                        sleepJob = launch {
                            val wait = endAt - System.currentTimeMillis()
                            if (wait > 0) delay(wait)
                            player?.pause()
                            settingsRepository.saveSleepTimer(0L, false)
                        }
                    }
                }
        }
    }

    private fun clearSleepTimer() {
        sleepAtEndOfTrack = false
        serviceScope.launch { settingsRepository.saveSleepTimer(0L, false) }
    }

    // --- headphones only ---

    private var stopOutputWatcher: (() -> Unit)? = null

    private fun registerOutputWatcher() {
        stopOutputWatcher = AudioOutputs.watch(this) {
            // Bluetooth や USB が外れてスピーカーだけになったら止める（有線は noisy でも止まる）
            val p = player ?: return@watch
            if (headphonesOnly && p.isPlaying && !AudioOutputs.hasExternalOutput(this)) {
                p.pause()
            }
        }
    }

    private fun showSpeakerBlockedToast() {
        val japanese = when (language) {
            "ja" -> true
            "en" -> false
            else -> Locale.getDefault().language == "ja"
        }
        val message = if (japanese) {
            "イヤホンをつなぐと再生できます（headphones only）"
        } else {
            "Connect headphones to play (headphones only)"
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onDestroy() {
        saveResumePoint()
        stopOutputWatcher?.invoke()
        stopOutputWatcher = null
        serviceScope.cancel()
        audioEffectManager?.release()
        audioEffectManager = null
        boundAudioSessionId = 0
        mediaLibrarySession?.run {
            player.release()
            release()
            mediaLibrarySession = null
        }
        super.onDestroy()
    }

    private inner class LibrarySessionCallback : MediaLibrarySession.Callback {
        // TODO: Implement media browsing (MediaItems lookup) callbacks here later

        override fun onPlayerCommandRequest(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            playerCommand: Int
        ): Int {
            // headphones only: 外部出力が無いときの「再生」だけを断る（一時停止は通す）
            val isPlayRequest = playerCommand == Player.COMMAND_PLAY_PAUSE && !session.player.playWhenReady
            if (isPlayRequest && headphonesOnly && !AudioOutputs.hasExternalOutput(this@MoriginalPlaybackService)) {
                showSpeakerBlockedToast()
                return SessionResult.RESULT_ERROR_PERMISSION_DENIED
            }
            return super.onPlayerCommandRequest(session, controller, playerCommand)
        }

        // 通知の再開ボタンや Bluetooth の再生ボタンから、前回のキューで再開する
        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val future = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
            serviceScope.launch {
                val resume = loadResumeItems()
                if (resume != null) future.set(resume)
                else future.setException(UnsupportedOperationException("No saved queue"))
            }
            return future
        }
    }
}
