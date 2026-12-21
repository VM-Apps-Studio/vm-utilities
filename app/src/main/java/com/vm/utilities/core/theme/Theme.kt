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

val VmAccentPalettes: List<AccentPalette> = listOf(
    AccentPalette("blue", Color(0xFF1A56DB), Color(0xFFDCE7FF), Color(0xFF001B4D), Color(0xFFA8C7FA), Color(0xFF062E6F), Color(0xFF174EA6), Color(0xFFDCE7FF)),
    AccentPalette("teal", Color(0xFF006A6A), Color(0xFFC2F0EE), Color(0xFF002020), Color(0xFF80D5D4), Color(0xFF003737), Color(0xFF004F4F), Color(0xFFC2F0EE)),
    AccentPalette("green", GreenPrimaryLight, GreenContainerLight, GreenOnContainerLight, GreenPrimaryDark, GreenOnPrimaryDark, GreenContainerDark, GreenOnContainerDark),
    AccentPalette("purple", Color(0xFF6750A4), Color(0xFFEADDFF), Color(0xFF21005D), Color(0xFFD0BCFF), Color(0xFF381E72), Color(0xFF4F378B), Color(0xFFEADDFF)),
    AccentPalette("saffron", Color(0xFFB45309), Color(0xFFFFE5B8), Color(0xFF3B1A00), Color(0xFFFFB963), Color(0xFF4B2800), Color(0xFF6D3B00), Color(0xFFFFE5B8)),
    AccentPalette("rose", Color(0xFFB42357), Color(0xFFFFD9E3), Color(0xFF3E001A), Color(0xFFFFB1C7), Color(0xFF65002B), Color(0xFF8D0A40), Color(0xFFFFD9E3))
)

fun accentByKey(key: String): AccentPalette =
    VmAccentPalettes.firstOrNull { it.key == key } ?: VmAccentPalettes[2]

private fun buildLightScheme(accent: AccentPalette): ColorScheme = lightColorScheme(
    primary = accent.primaryLight,
    onPrimary = Color.White,
    primaryContainer = accent.containerLight,
    onPrimaryContainer = accent.onContainerLight,
    secondary = SecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = accent.containerLight.copy(alpha = 0.7f),
    onSecondaryContainer = accent.onContainerLight,
    background = Color(0xFFF4F6F9),
    surface = Color(0xFFF4F6F9),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFECEFF4),
    surfaceContainerHigh = Color(0xFFE4E8EF),
    surfaceContainerHighest = Color(0xFFDADFE8),
    surfaceVariant = Color(0xFFE4E8EF),
    onBackground = Color(0xFF171A18),
    onSurface = Color(0xFF171A18),
    onSurfaceVariant = Color(0xFF484E49),
    error = ErrorLight,
    onError = OnErrorLight
)

private fun buildDarkScheme(accent: AccentPalette, amoled: Boolean): ColorScheme {
    val bg = if (amoled) Color.Black else Color(0xFF101311)
    val lowest = if (amoled) Color.Black else Color(0xFF0A0D0B)
    val low = if (amoled) Color(0xFF0B0B0B) else Color(0xFF161A17)
    val def = if (amoled) Color(0xFF121212) else Color(0xFF1C201D)
    val high = if (amoled) Color(0xFF1B1B1B) else Color(0xFF252A26)
    val highest = if (amoled) Color(0xFF242424) else Color(0xFF303531)

    return darkColorScheme(
        primary = accent.primaryDark,
        onPrimary = accent.onPrimaryDark,
        primaryContainer = accent.containerDark,
        onPrimaryContainer = accent.onContainerDark,
        secondary = accent.primaryDark.copy(alpha = 0.85f),
        onSecondary = accent.onPrimaryDark,
        secondaryContainer = accent.containerDark.copy(alpha = 0.65f),
        onSecondaryContainer = accent.onContainerDark,
        background = bg,
        surface = bg,
        surfaceContainerLowest = lowest,
        surfaceContainerLow = low,
        surfaceContainer = def,
        surfaceContainerHigh = high,
        surfaceContainerHighest = highest,
        surfaceVariant = high,
        onBackground = Color(0xFFE6EAE6),
        onSurface = Color(0xFFE6EAE6),
        onSurfaceVariant = Color(0xFFB5BCB6),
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
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0B0B0B),
            surfaceContainer = Color(0xFF121212),
            surfaceContainerHigh = Color(0xFF1B1B1B),
            surfaceContainerHighest = Color(0xFF242424)
        )
    } else if (!useDark && accentColor == "dynamic") {
        baseScheme.copy(
            background = Color(0xFFF4F6F9),
            surface = Color(0xFFF4F6F9),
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
