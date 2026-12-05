package io.github.drawerdev.musicplayer.device

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.provider.Settings

/**
 * quiet mode: 着信音・通知音・システム音を消し、オフで元に戻す。
 *
 * アラーム（時計アプリのアラーム・タイマー）は触らない。Android はアラームをミュートさせず、時計アプリも鳴る瞬間に
 * 音量を設定し直すので消せないうえ、元に戻すときに時計アプリ側の音量を上書きしてしまうため。
 *
 * おやすみモードの設定（NotificationManager.Policy）は書き換えない。ユーザー自身のおやすみモード設定を壊さないため、
 * ストリームの音量をミュートし、オンにする前の値を保存して戻す。
 * 着信のストリームを消すと着信モードが変わるので、通知ポリシーへのアクセス権が要る。
 * 5.x にはこのアクセス権もミュート指定（ADJUST_MUTE）も無いので、音量を 0 にするだけで消す。
 */
object QuietMode {

    private val STREAMS = intArrayOf(
        AudioManager.STREAM_RING,
        AudioManager.STREAM_NOTIFICATION,
        AudioManager.STREAM_SYSTEM
    )

    /** アラームも消していた版が保存した値の並び。その値で戻すときだけ使う */
    private val LEGACY_STREAMS = intArrayOf(
        AudioManager.STREAM_RING,
        AudioManager.STREAM_NOTIFICATION,
        AudioManager.STREAM_ALARM,
        AudioManager.STREAM_SYSTEM
    )

    fun hasAccess(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        return notificationManager?.isNotificationPolicyAccessGranted == true
    }

    fun accessSettingsIntent(): Intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)

    /** 音を消して、戻すための値（着信モード, 各ストリームの音量）を返す。 */
    fun mute(context: Context): String {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val saved = listOf(audioManager.ringerMode) + STREAMS.map { audioManager.getStreamVolume(it) }
        STREAMS.forEach { stream ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                runCatching { audioManager.adjustStreamVolume(stream, AudioManager.ADJUST_MUTE, 0) }
            }
            // ミュートできないストリームと 5.x は、最小音量まで下げる
            runCatching { audioManager.setStreamVolume(stream, 0, 0) }
        }
        return saved.joinToString(",")
    }

    /** mute() が返した値で元に戻す。 */
    fun restore(context: Context, saved: String) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            // 前の版がミュートしたアラームも解く。ミュートしていないストリームの解除は何も変えない
            LEGACY_STREAMS.forEach { stream ->
                runCatching { audioManager.adjustStreamVolume(stream, AudioManager.ADJUST_UNMUTE, 0) }
            }
        }
        val values = saved.split(",").mapNotNull { it.trim().toIntOrNull() }
        // アラームも消していた版でオンにしたままなら、その版の並びで戻す（下げたアラームの音量も戻す）
        val streams = when (values.size) {
            STREAMS.size + 1 -> STREAMS
            LEGACY_STREAMS.size + 1 -> LEGACY_STREAMS
            else -> return
        }
        streams.forEachIndexed { i, stream ->
            runCatching { audioManager.setStreamVolume(stream, values[i + 1], 0) }
        }
        runCatching { audioManager.ringerMode = values[0] }
    }

    /**
     * quiet mode がオンのときに、ユーザーが端末本体の音量キーやクイック設定で着信・通知を元に戻したかを判定する。
     * Android 6.0 以降で、着信モードが NORMAL に戻っており、かつ着信音量が 1 以上に戻っていれば「外部で解除された」とみなす。
     */
    fun isExternallyUnmuted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val ringMuted = runCatching { audioManager.isStreamMute(AudioManager.STREAM_RING) }.getOrDefault(true)
        val ringVol = audioManager.getStreamVolume(AudioManager.STREAM_RING)
        return audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL && !ringMuted && ringVol > 0
    }
}
