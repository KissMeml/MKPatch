package top.mkpatch.config

import android.content.Context
import android.os.Build
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

val Context.dataStore by preferencesDataStore(name = "theme_settings")

enum class ThemeMode(val value: Int) {
    SYSTEM(0),
    LIGHT(1),
    DARK(2);

    companion object {
        fun fromValue(value: Int): ThemeMode = entries.firstOrNull { it.value == value } ?: SYSTEM
    }
}

enum class FloatingGlassLevel(val value: Int, val alpha: Float) {
    STANDARD(0, 0.40f),
    ENHANCED(1, 0.28f),
    HIGH_TRANSPARENCY(2, 0.16f);

    companion object {
        fun fromValue(value: Int): FloatingGlassLevel =
            entries.firstOrNull { it.value == value } ?: ENHANCED
    }
}

data class ThemeSettings(
    val backgroundImageUri: String,
    val useMonet: Boolean,
    val customColor: Int,
    val themeMode: ThemeMode,
    val useFloatingGlassBottomBar: Boolean,
    val useFloatingGlassBottomBarBlur: Boolean,
    val cardBackgroundAlphaPercent: Int,
    val floatingGlassLevel: FloatingGlassLevel = FloatingGlassLevel.ENHANCED,
)

const val DEFAULT_CUSTOM_COLOR = 0xFF3482FF.toInt()
const val CARD_BACKGROUND_ALPHA_MIN = 10
const val CARD_BACKGROUND_ALPHA_MAX = 91
const val DEFAULT_CARD_BACKGROUND_ALPHA_PERCENT = 60

object ThemeConfig {
    val BG_IMAGE_URI = stringPreferencesKey("bg_image_uri")
    val USE_MONET = booleanPreferencesKey("use_monet")
    val CUSTOM_COLOR = intPreferencesKey("custom_color")
    val THEME_MODE = intPreferencesKey("theme_mode")
    val USE_FLOATING_GLASS_BOTTOM_BAR = booleanPreferencesKey("use_floating_glass_bottom_bar")
    val USE_FLOATING_GLASS_BOTTOM_BAR_BLUR = booleanPreferencesKey("use_floating_glass_bottom_bar_blur")
    val CARD_BACKGROUND_ALPHA_PERCENT = intPreferencesKey("card_background_alpha_percent")
    val FLOATING_GLASS_LEVEL = intPreferencesKey("floating_glass_level")

    fun isFloatingGlassBottomBarBlurSupported(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    }

    fun getThemeFlow(context: Context) = context.dataStore.data.map { prefs ->
        ThemeSettings(
            backgroundImageUri = prefs[BG_IMAGE_URI] ?: "",
            useMonet = prefs[USE_MONET] ?: false,
            customColor = prefs[CUSTOM_COLOR] ?: DEFAULT_CUSTOM_COLOR,
            themeMode = ThemeMode.fromValue(prefs[THEME_MODE] ?: ThemeMode.SYSTEM.value),
            useFloatingGlassBottomBar = prefs[USE_FLOATING_GLASS_BOTTOM_BAR] ?: false,
            useFloatingGlassBottomBarBlur = prefs[USE_FLOATING_GLASS_BOTTOM_BAR_BLUR] ?: isFloatingGlassBottomBarBlurSupported(),
            cardBackgroundAlphaPercent = (prefs[CARD_BACKGROUND_ALPHA_PERCENT] ?: DEFAULT_CARD_BACKGROUND_ALPHA_PERCENT)
                .coerceIn(CARD_BACKGROUND_ALPHA_MIN, CARD_BACKGROUND_ALPHA_MAX),
            floatingGlassLevel = FloatingGlassLevel.fromValue(
                prefs[FLOATING_GLASS_LEVEL] ?: FloatingGlassLevel.ENHANCED.value,
            ),
        )
    }
}
