package top.nkbe.npatch.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import top.nkbe.npatch.config.DEFAULT_CUSTOM_COLOR
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

@Composable
fun LSPTheme(
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    useMonet: Boolean = false,
    customColor: Int = DEFAULT_CUSTOM_COLOR,
    content: @Composable () -> Unit
) {
    val controller = remember(isDarkTheme, useMonet, customColor) {
        if (useMonet) {
            ThemeController(ColorSchemeMode.MonetSystem)
        } else {
            ThemeController(
                if (isDarkTheme) ColorSchemeMode.Dark else ColorSchemeMode.Light,
                lightColors = miuiLightColors(Color(customColor)),
                darkColors = miuiDarkColors(Color(customColor)),
            )
        }
    }
    MiuixTheme(
        controller = controller,
        content = content
    )
}

/**
 * MiuiX 的蓝白配色：背景、卡片保持纯白/浅灰，只把强调色替换成主题色。
 *
 * 不使用 Monet 从种子色生成整套配色，否则浅色界面会被 Material You 染成
 * 带灰紫的底色，看起来不像 MIUI/HyperOS。
 */
private fun miuiLightColors(accent: Color): Colors = lightColorScheme().copy(
    primary = accent,
    primaryVariant = accent,
    disabledPrimary = lerp(accent, Color.White, 0.78f),
    disabledOnPrimary = lerp(accent, Color.White, 0.92f),
    disabledPrimaryButton = lerp(accent, Color.White, 0.78f),
    disabledPrimarySlider = lerp(accent, Color.White, 0.68f),
    primaryContainer = lerp(accent, Color.White, 0.30f),
    tertiaryContainer = lerp(accent, Color.White, 0.92f),
    onTertiaryContainer = accent,
    tertiaryContainerVariant = lerp(accent, Color.White, 0.92f),
    sliderKeyPointForeground = lerp(accent, Color.White, 0.35f),
)

private fun miuiDarkColors(accent: Color): Colors {
    // 深色模式下把强调色稍微提亮，保证在 #242424 背景上可读。
    val bright = lerp(accent, Color.White, 0.18f)
    return darkColorScheme().copy(
        primary = bright,
        primaryVariant = bright,
        disabledPrimary = lerp(bright, Color.Black, 0.62f),
        disabledOnPrimary = lerp(bright, Color.Black, 0.30f),
        disabledPrimaryButton = lerp(bright, Color.Black, 0.62f),
        disabledPrimarySlider = lerp(bright, Color.Black, 0.50f),
        primaryContainer = lerp(bright, Color.Black, 0.28f),
        tertiaryContainer = lerp(bright, Color.Black, 0.70f),
        onTertiaryContainer = lerp(bright, Color.White, 0.20f),
        tertiaryContainerVariant = lerp(bright, Color.Black, 0.70f),
        sliderKeyPointForeground = lerp(bright, Color.White, 0.25f),
    )
}
