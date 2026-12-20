package com.vm.utilities.core.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

private val BilingualPlatformStyle = PlatformTextStyle(includeFontPadding = false)
private val BilingualLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

private fun lockedStyle(
    fontSize: TextUnit,
    lineHeight: TextUnit,
    fontWeight: FontWeight = FontWeight.Normal,
    letterSpacing: TextUnit = 0.sp
): TextStyle = TextStyle(
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontWeight = fontWeight,
    letterSpacing = letterSpacing,
    platformStyle = BilingualPlatformStyle,
    lineHeightStyle = BilingualLineHeightStyle
)

val VmTypography = Typography(
    displayLarge = lockedStyle(57.sp, 64.sp, FontWeight.Normal, (-0.25).sp),
    displayMedium = lockedStyle(45.sp, 52.sp, FontWeight.Normal),
    displaySmall = lockedStyle(36.sp, 44.sp, FontWeight.Normal),
    headlineLarge = lockedStyle(28.sp, 36.sp, FontWeight.Bold),
    headlineMedium = lockedStyle(22.sp, 30.sp, FontWeight.SemiBold),
    headlineSmall = lockedStyle(20.sp, 28.sp, FontWeight.SemiBold),
    titleLarge = lockedStyle(20.sp, 28.sp, FontWeight.SemiBold),
    titleMedium = lockedStyle(16.sp, 24.sp, FontWeight.Medium, 0.15.sp),
    titleSmall = lockedStyle(14.sp, 20.sp, FontWeight.Medium, 0.1.sp),
    bodyLarge = lockedStyle(16.sp, 24.sp, FontWeight.Normal, 0.15.sp),
    bodyMedium = lockedStyle(14.sp, 20.sp, FontWeight.Normal, 0.25.sp),
    bodySmall = lockedStyle(12.sp, 16.sp, FontWeight.Normal, 0.4.sp),
    labelLarge = lockedStyle(14.sp, 20.sp, FontWeight.Medium, 0.1.sp),
    labelMedium = lockedStyle(12.sp, 16.sp, FontWeight.Medium, 0.5.sp),
    labelSmall = lockedStyle(11.sp, 16.sp, FontWeight.Medium, 0.5.sp)
)
