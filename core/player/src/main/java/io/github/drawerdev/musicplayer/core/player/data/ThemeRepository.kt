package io.github.drawerdev.musicplayer.core.player.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * テーマ（アクセントカラー）の永続化を担当する。
 * UIレイヤー（Compose）に依存しないよう、色はHex文字列またはIntで扱う。
 */
class ThemeRepository(private val context: Context) {

    companion object {
        val ACCENT_COLOR_KEY = stringPreferencesKey("accent_color")
        const val DEFAULT_ACCENT_COLOR = "#FF81D8D0"
    }

    /**
     * アクセントカラーをHex文字列（#AARRGGBB）で取得する。
     */
    fun getAccentColorHex(): Flow<String> {
        return context.themeDataStore.data.map { prefs ->
            prefs[ACCENT_COLOR_KEY] ?: DEFAULT_ACCENT_COLOR
        }
    }

    suspend fun saveAccentColorHex(hex: String) {
        context.themeDataStore.edit { prefs ->
            prefs[ACCENT_COLOR_KEY] = hex
        }
    }
}
