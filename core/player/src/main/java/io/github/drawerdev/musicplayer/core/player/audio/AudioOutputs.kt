package io.github.drawerdev.musicplayer.core.player.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi

/**
 * 端末の音声出力先を調べる。
 * 「headphones only」の判定と、設定画面の出力先表示に使う。
 *
 * 出力先の一覧（AudioDeviceInfo）は Android 6.0 から。5.x では古い判定（有線・Bluetooth の有無）で代わりにする。
 * 5.x では USB オーディオは見分けられない。
 */
object AudioOutputs {

    enum class Kind { SPEAKER, WIRED, BLUETOOTH, USB, OTHER }

    /** 本体スピーカー以外の出力（イヤホン・Bluetooth・USB など）が今つながっているか。 */
    fun hasExternalOutput(context: Context): Boolean =
        currentKinds(context).any { it != Kind.SPEAKER }

    /** 今つながっている出力先の種類。 */
    fun currentKinds(context: Context): Set<Kind> {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            currentKindsFromDevices(audioManager)
        } else {
            currentKindsLegacy(audioManager)
        }
    }

    /**
     * 出力先が変わったら [onChange] を呼ぶ（メインスレッド）。返り値を呼ぶと見張りをやめる。
     * 5.x では、有線の抜き差しと「音が外に漏れそう」（Bluetooth・有線が外れた）の通知で代わりにする。
     */
    fun watch(context: Context, onChange: () -> Unit): () -> Unit {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            watchDevices(context, onChange)
        } else {
            watchLegacy(context, onChange)
        }
    }

    /** 端末の出力サンプルレート（Hz）。取れなければ null。 */
    fun outputSampleRate(context: Context): Int? {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()
    }

    @RequiresApi(Build.VERSION_CODES.M)
    private fun currentKindsFromDevices(audioManager: AudioManager): Set<Kind> =
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .mapNotNull { kindOf(it.type) }
            .toSet()

    @Suppress("DEPRECATION")
    private fun currentKindsLegacy(audioManager: AudioManager): Set<Kind> = buildSet {
        add(Kind.SPEAKER)
        if (audioManager.isWiredHeadsetOn) add(Kind.WIRED)
        if (audioManager.isBluetoothA2dpOn) add(Kind.BLUETOOTH)
    }

    @RequiresApi(Build.VERSION_CODES.M)
    private fun watchDevices(context: Context, onChange: () -> Unit): () -> Unit {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) = onChange()
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) = onChange()
        }
        audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        return { audioManager.unregisterAudioDeviceCallback(callback) }
    }

    private fun watchLegacy(context: Context, onChange: () -> Unit): () -> Unit {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) = onChange()
        }
        val filter = IntentFilter().apply {
            addAction(AudioManager.ACTION_HEADSET_PLUG)
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        }
        // 5.x だけで通る道。受信の公開範囲を指定する引数は Android 13 からなので付けない
        @Suppress("UnspecifiedRegisterReceiverFlag")
        context.registerReceiver(receiver, filter)
        return { runCatching { context.unregisterReceiver(receiver) } }
    }

    private fun kindOf(type: Int): Kind? = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> Kind.SPEAKER
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_LINE_ANALOG,
        AudioDeviceInfo.TYPE_AUX_LINE -> Kind.WIRED
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        TYPE_BLE_HEADSET,
        TYPE_BLE_SPEAKER -> Kind.BLUETOOTH
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_ACCESSORY,
        AudioDeviceInfo.TYPE_USB_HEADSET -> Kind.USB
        AudioDeviceInfo.TYPE_LINE_DIGITAL,
        AudioDeviceInfo.TYPE_HDMI,
        AudioDeviceInfo.TYPE_DOCK -> Kind.OTHER
        // 受話口・電話回線・内部バスなどは「出力先」として数えない
        else -> null
    }

    // API 31 で追加された定数（古い版でも比較だけならそのまま使える値）
    private const val TYPE_BLE_HEADSET = 26
    private const val TYPE_BLE_SPEAKER = 27
}
