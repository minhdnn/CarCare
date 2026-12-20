package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

// =============================================================================
// CarCare Automotive Premium — Midnight Blue / Mint Precision Palette
// =============================================================================

// --- Dark Theme Tokens (Primary Midnight Blue Craft) ---
val MidnightBgPrimary = Color(0xFF090D16)
val MidnightSurfacePrimary = Color(0xFF131B2E)
val MidnightSurfaceSecondary = Color(0xFF182239)
val MidnightSurfaceElevated = Color(0xFF1E2940)
val MidnightSurfaceHighest = Color(0xFF25314A)
val MidnightInputSurface = Color(0xFF10182A)
val MidnightSelectedSurface = Color(0xFF223452)

val MidnightBluePrimary = Color(0xFF8EB8FF)
val MidnightBlueStrong = Color(0xFF6EA0F5)
val MidnightPrimaryContainer = Color(0xFF243858)
val MidnightOnPrimaryContainer = Color(0xFFDCE8FF)

val MidnightMint = Color(0xFF8DDCC1)
val MidnightMintContainer = Color(0xFF193B35)
val MidnightOnMintContainer = Color(0xFFCFF7E8)

val MidnightAmber = Color(0xFFF0C477)
val MidnightWarningContainer = Color(0xFF443823)
val MidnightOnWarningContainer = Color(0xFFFCE3B4)

val MidnightRacingRed = Color(0xFFFF9295)
val MidnightErrorContainer = Color(0xFF48252D)
val MidnightOnErrorContainer = Color(0xFFFFD9DA)

val MidnightInfoAccent = Color(0xFF9CC7F5)
val MidnightIndigoAccent = Color(0xFFA5B4FC)

val MidnightTextPrimary = Color(0xFFEDF2FC)
val MidnightTextSecondary = Color(0xFFB1BCD1)
val MidnightTextTertiary = Color(0xFF8492AC)
val MidnightOutline = Color(0xFF35415A)
val MidnightDivider = Color(0xFF273249)

// --- Light Theme Tokens (Crisp High-Contrast Daylight Palette) ---
val DaylightBgPrimary = Color(0xFFE5ECF4)
val DaylightSurfacePrimary = Color(0xFFFFFFFF)
val DaylightSurfaceSecondary = Color(0xFFF1F5F9)
val DaylightSurfaceElevated = Color(0xFFFFFFFF)
val DaylightSurfaceHighest = Color(0xFFE2E8F0)
val DaylightInputSurface = Color(0xFFF8FAFC)
val DaylightSelectedSurface = Color(0xFFDBEAFE)

val DaylightBluePrimary = Color(0xFF1D4ED8)
val DaylightBlueStrong = Color(0xFF1E40AF)
val DaylightPrimaryContainer = Color(0xFFDBEAFE)
val DaylightOnPrimaryContainer = Color(0xFF0F2B6B)

val DaylightMint = Color(0xFF047857)
val DaylightMintContainer = Color(0xFFD1FAE5)
val DaylightOnMintContainer = Color(0xFF064E3B)

val DaylightAmber = Color(0xFFB45309)
val DaylightWarningContainer = Color(0xFFFEF3C7)
val DaylightOnWarningContainer = Color(0xFF78350F)

val DaylightRacingRed = Color(0xFFB91C1C)
val DaylightErrorContainer = Color(0xFFFEE2E2)
val DaylightOnErrorContainer = Color(0xFF7F1D1D)

val DaylightInfoAccent = Color(0xFF1D4ED8)
val DaylightIndigoAccent = Color(0xFF4338CA)

val DaylightTextPrimary = Color(0xFF0A0F1A)
val DaylightTextSecondary = Color(0xFF2D3748)
val DaylightTextTertiary = Color(0xFF475569)
val DaylightOutline = Color(0xFFB4C4D8)
val DaylightDivider = Color(0xFFCED9E6)

// --- Centralized Category & Analytics Accents ---
val HistorySelfMaintenanceAccent = Color(0xFF0E7490)
val HistoryInsuranceAccent = Color(0xFF6366F1)
val HistoryInspectionAccent = Color(0xFF0D9488)
val HistoryAccessoriesAccent = Color(0xFF8B5CF6)

val DistinctPieSlicePalette = listOf(
    Color(0xFFE11D48), // Rose Coral
    Color(0xFF0D9488), // Deep Teal
    Color(0xFFF59E0B), // Marigold Gold
    Color(0xFF0284C7), // Ocean Sky
    Color(0xFFC026D3), // Orchid Magenta
    Color(0xFF65A30D), // Lime Leaf
    Color(0xFF6366F1), // Periwinkle Indigo
    Color(0xFF06B6D4), // Crisp Cyan
    Color(0xFFEC4899), // Berry Pink
    Color(0xFF8B5CF6)  // Lavender Violet
)

/**
 * Ensures arbitrary icon/category/vehicle accent colors maintain comfortable legibility
 * when used as foreground text or icon tints on dark or light card surfaces.
 */
fun Color.adaptiveAccent(isDark: Boolean): Color {
    val lum = this.luminance()
    return if (isDark) {
        when {
            lum < 0.14f -> lerp(this, Color.White, 0.44f)
            lum < 0.28f -> lerp(this, Color.White, 0.30f)
            else -> this
        }
    } else {
        when {
            lum > 0.45f -> lerp(this, DaylightTextPrimary, 0.45f)
            lum > 0.30f -> lerp(this, DaylightTextPrimary, 0.22f)
            else -> this
        }
    }
}
