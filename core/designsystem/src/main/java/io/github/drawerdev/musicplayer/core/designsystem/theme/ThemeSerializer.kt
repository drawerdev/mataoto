package io.github.drawerdev.musicplayer.core.designsystem.theme

import android.util.Log // Wait, just use standard Kotlin, no need for android log if we don't have to
import androidx.compose.ui.graphics.Color
import org.json.JSONObject
import org.json.JSONException

/**
 * Handles importing and exporting MetroColors themes to and from JSON format.
 * This provides the foundation for users to create, share, and apply custom themes.
 */
object ThemeSerializer {
    
    // Extension function to convert Compose Color to ARGB hex string
    private fun Color.toHex(): String {
        val a = (this.alpha * 255).toInt()
        val r = (this.red * 255).toInt()
        val g = (this.green * 255).toInt()
        val b = (this.blue * 255).toInt()
        return String.format("#%02X%02X%02X%02X", a, r, g, b)
    }

    // Helper to parse hex string back to Compose Color
    private fun parseColor(hex: String): Color {
        return try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (e: Exception) {
            Color.Transparent // Fallback
        }
    }

    /**
     * Encodes a MetroColors instance into a JSON formatted string.
     */
    fun encodeThemeToJson(colors: MetroColors): String {
        val json = JSONObject()
        json.put("background", colors.background.toHex())
        if (colors.backgroundGradientEnd != null) {
            json.put("backgroundGradientEnd", colors.backgroundGradientEnd.toHex())
        }
        json.put("surface", colors.surface.toHex())
        json.put("primaryText", colors.primaryText.toHex())
        json.put("secondaryText", colors.secondaryText.toHex())
        json.put("accent", colors.accent.toHex())
        json.put("tileBackground", colors.tileBackground.toHex())
        json.put("isDark", colors.isDark)
        
        return json.toString(4)
    }

    /**
     * Decodes a JSON formatted string back into a MetroColors instance.
     * Returns null if parsing fails.
     */
    fun decodeThemeFromJson(jsonString: String): MetroColors? {
        return try {
            val json = JSONObject(jsonString)
            MetroColors(
                background = parseColor(json.getString("background")),
                backgroundGradientEnd = if (json.has("backgroundGradientEnd")) {
                    parseColor(json.getString("backgroundGradientEnd"))
                } else null,
                surface = parseColor(json.getString("surface")),
                primaryText = parseColor(json.getString("primaryText")),
                secondaryText = parseColor(json.getString("secondaryText")),
                accent = parseColor(json.getString("accent")),
                tileBackground = parseColor(json.getString("tileBackground")),
                isDark = json.getBoolean("isDark")
            )
        } catch (e: JSONException) {
            e.printStackTrace()
            null
        }
    }
}
