package com.vm.utilities.core.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

data class AccentPalette(
    val key: String,
    val primaryLight: Color,
    val containerLight: Color,
    val onContainerLight: Color,
    val primaryDark: Color,
    val onPrimaryDark: Color,
    val containerDark: Color,
    val onContainerDark: Color
)

/**
 * Cohesive single-family accent palettes inspired by calm modern system UIs:
 * - Dark mode: neutral charcoal surfaces + soft muted tinted container + crisp bright accent text
 * - Light mode: off-white canvas + pure white lifted cards + soft whisper-tint container
 * Eliminates clashing baby-blue/chalky/navy mismatches across chips, checkboxes, and buttons.
 */
val VmAccentPalettes: List<AccentPalette> = listOf(
    AccentPalette(
        key = "blue",
        primaryLight = Color(0xFF1D6FE2),
        containerLight = Color(0xFFE1EEFF),
        onContainerLight = Color(0xFF0E4FA8),
        primaryDark = Color(0xFF4D9EFF),
        onPrimaryDark = Color(0xFF061B33),
        containerDark = Color(0xFF172C47),
        onContainerDark = Color(0xFF6EB0FF)
    ),
    AccentPalette(
        key = "teal",
        primaryLight = Color(0xFF007B7B),
        containerLight = Color(0xFFD8F3F2),
        onContainerLight = Color(0xFF005252),
        primaryDark = Color(0xFF3CC4C2),
        onPrimaryDark = Color(0xFF042626),
        containerDark = Color(0xFF133333),
        onContainerDark = Color(0xFF62D6D4)
    ),
    AccentPalette(
        key = "green",
        primaryLight = GreenPrimaryLight,
        containerLight = GreenContainerLight,
        onContainerLight = GreenOnContainerLight,
        primaryDark = GreenPrimaryDark,
        onPrimaryDark = GreenOnPrimaryDark,
        containerDark = GreenContainerDark,
        onContainerDark = GreenOnContainerDark
    ),
    AccentPalette(
        key = "purple",
        primaryLight = Color(0xFF6B4EFF),
        containerLight = Color(0xFFECE7FF),
        onContainerLight = Color(0xFF452DB8),
        primaryDark = Color(0xFF9C86FF),
        onPrimaryDark = Color(0xFF1F1254),
        containerDark = Color(0xFF282047),
        onContainerDark = Color(0xFFB5A3FF)
    ),
    AccentPalette(
        key = "saffron",
        primaryLight = Color(0xFFC8640B),
        containerLight = Color(0xFFFFEBD6),
        onContainerLight = Color(0xFF873E00),
        primaryDark = Color(0xFFFF9F43),
        onPrimaryDark = Color(0xFF381900),
        containerDark = Color(0xFF3B2714),
        onContainerDark = Color(0xFFFFB56B)
    ),
    AccentPalette(
        key = "rose",
        primaryLight = Color(0xFFC92C63),
        containerLight = Color(0xFFFFE3ED),
        onContainerLight = Color(0xFF8A133F),
        primaryDark = Color(0xFFFF6B9E),
        onPrimaryDark = Color(0xFF3D061B),
        containerDark = Color(0xFF3D1A28),
        onContainerDark = Color(0xFFFF8DB4)
    )
)

fun accentByKey(key: String): AccentPalette =
    VmAccentPalettes.firstOrNull { it.key == key } ?: VmAccentPalettes[2]

private fun buildLightScheme(accent: AccentPalette): ColorScheme = lightColorScheme(
    primary = accent.primaryLight,
    onPrimary = Color.White,
    primaryContainer = accent.containerLight,
    onPrimaryContainer = accent.onContainerLight,
    secondary = accent.primaryLight,
    onSecondary = Color.White,
    secondaryContainer = accent.containerLight.copy(alpha = 0.85f),
    onSecondaryContainer = accent.onContainerLight,
    background = Color(0xFFF5F6F8),
    surface = Color(0xFFF5F6F8),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFEEF0F4),
    surfaceContainerHigh = Color(0xFFE7E9EE),
    surfaceContainerHighest = Color(0xFFDDE0E7),
    surfaceVariant = Color(0xFFE7E9EE),
    onBackground = Color(0xFF14161A),
    onSurface = Color(0xFF14161A),
    onSurfaceVariant = Color(0xFF5D636E),
    outline = Color(0xFF9AA0AA),
    outlineVariant = Color(0xFFD5D9E0),
    error = ErrorLight,
    onError = OnErrorLight
)

private fun buildDarkScheme(accent: AccentPalette, amoled: Boolean): ColorScheme {
    val bg = if (amoled) Color.Black else Color(0xFF0D0E10)
    val lowest = if (amoled) Color(0xFF09090B) else Color(0xFF141518)
    val low = if (amoled) Color(0xFF101012) else Color(0xFF17181C)
    val def = if (amoled) Color(0xFF141416) else Color(0xFF1C1D22)
    val high = if (amoled) Color(0xFF1B1C1F) else Color(0xFF22242A)
    val highest = if (amoled) Color(0xFF242529) else Color(0xFF2A2D34)

    return darkColorScheme(
        primary = accent.primaryDark,
        onPrimary = accent.onPrimaryDark,
        primaryContainer = accent.containerDark,
        onPrimaryContainer = accent.onContainerDark,
        secondary = accent.primaryDark,
        onSecondary = accent.onPrimaryDark,
        secondaryContainer = accent.containerDark,
        onSecondaryContainer = accent.onContainerDark,
        background = bg,
        surface = bg,
        surfaceContainerLowest = lowest,
        surfaceContainerLow = low,
        surfaceContainer = def,
        surfaceContainerHigh = high,
        surfaceContainerHighest = highest,
        surfaceVariant = high,
        onBackground = Color(0xFFECEDF0),
        onSurface = Color(0xFFECEDF0),
        onSurfaceVariant = Color(0xFF9FA4AE),
        outline = Color(0xFF525660),
        outlineVariant = Color(0xFF2E3138),
        error = ErrorDark,
        onError = OnErrorDark
    )
}

@Composable
fun VmUtilitiesTheme(
    themeMode: String = "system",
    accentColor: String = "green",
    amoledBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val baseScheme: ColorScheme = if (accentColor == "dynamic" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        val palette = accentByKey(accentColor)
        if (useDark) buildDarkScheme(palette, amoledBlack) else buildLightScheme(palette)
    }

    val finalScheme = if (useDark && amoledBlack && accentColor == "dynamic") {
        baseScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color(0xFF09090B),
            surfaceContainerLow = Color(0xFF101012),
            surfaceContainer = Color(0xFF141416),
            surfaceContainerHigh = Color(0xFF1B1C1F),
            surfaceContainerHighest = Color(0xFF242529)
        )
    } else if (!useDark && accentColor == "dynamic") {
        baseScheme.copy(
            background = Color(0xFFF5F6F8),
            surface = Color(0xFFF5F6F8),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = Color.White
        )
    } else {
        baseScheme
    }

    MaterialTheme(
        colorScheme = finalScheme,
        typography = VmTypography,
        content = content
    )
}
