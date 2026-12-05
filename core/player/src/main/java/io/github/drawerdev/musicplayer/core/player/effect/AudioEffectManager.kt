package io.github.drawerdev.musicplayer.core.player.effect

import android.media.audiofx.Equalizer
import android.util.Log

/**
 * Android標準のイコライザー（android.media.audiofx.Equalizer）を管理するクラス。
 * Audio Session ID に紐付けてエフェクトを適用する。
 */
class AudioEffectManager {
    private var equalizer: Equalizer? = null
    
    companion object {
        private const val TAG = "AudioEffectManager"
    }

    /**
     * 指定された audioSessionId で Equalizer を初期化する。
     */
    fun initEqualizer(audioSessionId: Int) {
        if (audioSessionId == 0) return
        
        try {
            // 他のアプリに干渉しないよう優先度0、再生中のセッションに適用
            release() // 既存のものがあれば解放
            equalizer = Equalizer(0, audioSessionId)
            Log.d(TAG, "Equalizer initialized with audioSessionId: $audioSessionId")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Equalizer", e)
        }
    }

    fun setEnabled(enabled: Boolean) {
        try {
            equalizer?.enabled = enabled
            Log.d(TAG, "Equalizer enabled: $enabled")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set Equalizer enabled: $enabled", e)
        }
    }

    fun getEnabled(): Boolean {
        return equalizer?.enabled ?: false
    }

    /**
     * プリセットを適用する。
     */
    fun usePreset(presetIndex: Short) {
        try {
            equalizer?.usePreset(presetIndex)
            Log.d(TAG, "Equalizer preset applied: $presetIndex")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to apply preset: $presetIndex", e)
        }
    }

    /**
     * 特定のバンドのレベルを設定する。
     */
    fun setBandLevel(band: Short, level: Short) {
        try {
            equalizer?.setBandLevel(band, level)
            Log.d(TAG, "Equalizer band $band set to $level")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set band level for band: $band", e)
        }
    }

    fun getNumberOfBands(): Short {
        return equalizer?.numberOfBands ?: 0
    }

    fun getBandLevelRange(): ShortArray {
        return equalizer?.bandLevelRange ?: shortArrayOf(-1500, 1500)
    }

    fun getCenterFreq(band: Short): Int {
        return equalizer?.getCenterFreq(band) ?: 0
    }

    fun getNumberOfPresets(): Short {
        return equalizer?.numberOfPresets ?: 0
    }

    fun getPresetName(preset: Short): String {
        return equalizer?.getPresetName(preset) ?: "Unknown"
    }

    fun release() {
        equalizer?.release()
        equalizer = null
        Log.d(TAG, "Equalizer released")
    }
}
