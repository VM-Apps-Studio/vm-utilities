package com.vm.utilities.core.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * VM Universal Single Design System — Layer 1: Design Tokens
 * Single Source of Truth for all colors, spacing, radii, heights, borders, shadows, and motion.
 * Changing any value here propagates atomically across the entire VM Utilities app.
 */
object VmTokens {

    /** 4pt spacing scale */
    object Space {
        val xs = 4.dp
        val sm = 8.dp
        val md = 12.dp
        val lg = 16.dp
        val xl = 24.dp
    }

    /** Typography tweaks for unified controls */
    object Type {
        val floatingLabelSize = 13.sp
    }

    /** Corner radius scale */
    object Radius {
        val sm = 8.dp
        val md = 12.dp
        val lg = 16.dp
        val xl = 24.dp
        val pill = 99.dp
    }

    /** Locked control heights */
    object Size {
        val micro = 30.dp
        val chip = 32.dp
        val pill = 34.dp
        val iconBtn = 36.dp
        val primaryBtn = 38.dp
        val compactInput = 44.dp
        val notchedInput = 50.dp
    }

    /** Border strokes & shadow elevations */
    object Stroke {
        val hairline = 1.dp
        val focus = 1.dp
    }

    object Shadow {
        val none = 0.dp
        val card = 0.5.dp
        val control = 0.5.dp
        val primaryBtn = 1.5.dp
        val focusedInput = 1.5.dp
    }

    /** Opacity tokens */
    object Alpha {
        const val divider = 0.30f
        const val focusBorder = 0.70f
        const val selectedPillLight = 0.16f
        const val selectedPillDark = 0.20f
        const val disabled = 0.40f
    }

    /** Dedicated full-screen dark ringing alarm overlay tokens */
    object AlarmOverlay {
        val overheatAccent = Color(0xFFFF6B6B)
        val overheatGlow = Color(0xFF3A1A1E)
        val bgBase = Color(0xFF0C1016)
        val bgBottom = Color(0xFF141B24)
        val onAccent = Color(0xFF14181F)
    }

    /** Motion durations (ms) */
    object Motion {
        const val fast = 150
        const val normal = 220
        const val sheet = 280
    }

    /** Theme-aware semantic surface helpers (5-layer tonal hierarchy) */
    @Composable
    fun elevatedControlColor(): Color {
        val cs = MaterialTheme.colorScheme
        return if (cs.background.luminance() < 0.5f) cs.surfaceContainerHighest else cs.surfaceContainerLowest
    }

    @Composable
    fun utilityControlColor(): Color = MaterialTheme.colorScheme.surfaceContainerHigh

    @Composable
    fun groupCardColor(): Color = MaterialTheme.colorScheme.surfaceContainer

    @Composable
    fun sheetShellColor(): Color = MaterialTheme.colorScheme.surfaceContainerHigh

    @Composable
    fun selectedPillBg(): Color {
        val cs = MaterialTheme.colorScheme
        val alpha = if (cs.background.luminance() < 0.5f) Alpha.selectedPillDark else Alpha.selectedPillLight
        return cs.primary.copy(alpha = alpha)
    }

    @Composable
    fun dividerColor(): Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = Alpha.divider)
}
