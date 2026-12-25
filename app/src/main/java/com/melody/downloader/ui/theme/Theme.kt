package com.melody.downloader.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.melody.downloader.model.AccentPreset
import com.melody.downloader.model.ThemeMode

data class MelodyColors(
    val primary: Color,
    val vibrant: Color,
    val deep: Color,
    val softTint: Color,
    val surface: Color,
    val background: Color,
    val cardBorder: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val isDark: Boolean
)

val LocalMelodyColors = staticCompositionLocalOf {
    MelodyColors(
        primary = Color(0xFF0D6EFF),
        vibrant = Color(0xFF00A6FF),
        deep = Color(0xFF0048C7),
        softTint = Color(0xFFEAF3FF),
        surface = Color(0xFFFFFFFF),
        background = Color(0xFFF6FAFF),
        cardBorder = Color(0xFFD6E6FA),
        inkPrimary = Color(0xFF090E1A),
        inkSecondary = Color(0xFF1F2B3F),
        inkMuted = Color(0xFF536682),
        isDark = false
    )
}

@Composable
fun MelodyTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    accentPreset: AccentPreset = AccentPreset.ELECTRIC_BLUE,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val primary = Color(accentPreset.primaryHex)
    val vibrant = Color(accentPreset.secondaryHex)
    val deep = Color(accentPreset.deepHex)
    val softTint = if (isDark) Color(0xFF13223A) else Color(accentPreset.softTintHex)

    val melodyColors = if (isDark) {
        MelodyColors(
            primary = vibrant,
            vibrant = primary,
            deep = primary,
            softTint = softTint,
            surface = Color(0xFF0F192B),
            background = Color(0xFF080E1A),
            cardBorder = Color(0xFF1E3252),
            inkPrimary = Color(0xFFF4F8FF),
            inkSecondary = Color(0xFFD6E2F5),
            inkMuted = Color(0xFF8CA2C4),
            isDark = true
        )
    } else {
        MelodyColors(
            primary = primary,
            vibrant = vibrant,
            deep = deep,
            softTint = softTint,
            surface = Color(0xFFFFFFFF),
            background = Color(0xFFF7FAFF),
            cardBorder = Color(0xFFD7E6FA),
            inkPrimary = Color(0xFF090E1A),
            inkSecondary = Color(0xFF1F2B3F),
            inkMuted = Color(0xFF526580),
            isDark = false
        )
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = melodyColors.primary,
            onPrimary = Color.White,
            secondary = melodyColors.vibrant,
            onSecondary = Color.White,
            background = melodyColors.background,
            onBackground = melodyColors.inkPrimary,
            surface = melodyColors.surface,
            onSurface = melodyColors.inkPrimary,
            surfaceVariant = melodyColors.softTint,
            onSurfaceVariant = melodyColors.inkSecondary,
            outline = melodyColors.cardBorder
        )
    } else {
        lightColorScheme(
            primary = melodyColors.primary,
            onPrimary = Color.White,
            secondary = melodyColors.vibrant,
            onSecondary = Color.White,
            background = melodyColors.background,
            onBackground = melodyColors.inkPrimary,
            surface = melodyColors.surface,
            onSurface = melodyColors.inkPrimary,
            surfaceVariant = melodyColors.softTint,
            onSurfaceVariant = melodyColors.inkSecondary,
            outline = melodyColors.cardBorder
        )
    }

    CompositionLocalProvider(LocalMelodyColors provides melodyColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
