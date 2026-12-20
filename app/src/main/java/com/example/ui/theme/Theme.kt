package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) {
    SYSTEM("Theo hệ thống"),
    LIGHT("Sáng"),
    DARK("Tối")
}

@Immutable
data class CarCareColors(
    val isDark: Boolean,
    val background: Color,
    val surfacePrimary: Color,
    val surfaceSecondary: Color,
    val surfaceElevated: Color,
    val surfaceHighest: Color,
    val inputSurface: Color,
    val selectedSurface: Color,
    val accentBlue: Color,
    val accentBlueStrong: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val mint: Color,
    val mintContainer: Color,
    val onMintContainer: Color,
    val amber: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val racingRed: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val infoAccent: Color,
    val indigoAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val outline: Color,
    val subtleDivider: Color
)

val DarkCarCareColors = CarCareColors(
    isDark = true,
    background = MidnightBgPrimary,
    surfacePrimary = MidnightSurfacePrimary,
    surfaceSecondary = MidnightSurfaceSecondary,
    surfaceElevated = MidnightSurfaceElevated,
    surfaceHighest = MidnightSurfaceHighest,
    inputSurface = MidnightInputSurface,
    selectedSurface = MidnightSelectedSurface,
    accentBlue = MidnightBluePrimary,
    accentBlueStrong = MidnightBlueStrong,
    primaryContainer = MidnightPrimaryContainer,
    onPrimaryContainer = MidnightOnPrimaryContainer,
    mint = MidnightMint,
    mintContainer = MidnightMintContainer,
    onMintContainer = MidnightOnMintContainer,
    amber = MidnightAmber,
    warningContainer = MidnightWarningContainer,
    onWarningContainer = MidnightOnWarningContainer,
    racingRed = MidnightRacingRed,
    errorContainer = MidnightErrorContainer,
    onErrorContainer = MidnightOnErrorContainer,
    infoAccent = MidnightInfoAccent,
    indigoAccent = MidnightIndigoAccent,
    textPrimary = MidnightTextPrimary,
    textSecondary = MidnightTextSecondary,
    textTertiary = MidnightTextTertiary,
    outline = MidnightOutline,
    subtleDivider = MidnightDivider
)

val LightCarCareColors = CarCareColors(
    isDark = false,
    background = DaylightBgPrimary,
    surfacePrimary = DaylightSurfacePrimary,
    surfaceSecondary = DaylightSurfaceSecondary,
    surfaceElevated = DaylightSurfaceElevated,
    surfaceHighest = DaylightSurfaceHighest,
    inputSurface = DaylightInputSurface,
    selectedSurface = DaylightSelectedSurface,
    accentBlue = DaylightBluePrimary,
    accentBlueStrong = DaylightBlueStrong,
    primaryContainer = DaylightPrimaryContainer,
    onPrimaryContainer = DaylightOnPrimaryContainer,
    mint = DaylightMint,
    mintContainer = DaylightMintContainer,
    onMintContainer = DaylightOnMintContainer,
    amber = DaylightAmber,
    warningContainer = DaylightWarningContainer,
    onWarningContainer = DaylightOnWarningContainer,
    racingRed = DaylightRacingRed,
    errorContainer = DaylightErrorContainer,
    onErrorContainer = DaylightOnErrorContainer,
    infoAccent = DaylightInfoAccent,
    indigoAccent = DaylightIndigoAccent,
    textPrimary = DaylightTextPrimary,
    textSecondary = DaylightTextSecondary,
    textTertiary = DaylightTextTertiary,
    outline = DaylightOutline,
    subtleDivider = DaylightDivider
)

val LocalCarCareColors = staticCompositionLocalOf { DarkCarCareColors }

val MaterialTheme.carCareColors: CarCareColors
    @Composable
    @ReadOnlyComposable
    get() = LocalCarCareColors.current

private val DarkColorScheme = darkColorScheme(
    primary = MidnightBluePrimary,
    onPrimary = Color(0xFF091B3A),
    primaryContainer = MidnightPrimaryContainer,
    onPrimaryContainer = MidnightOnPrimaryContainer,
    secondary = MidnightMint,
    onSecondary = Color(0xFF082820),
    secondaryContainer = MidnightMintContainer,
    onSecondaryContainer = MidnightOnMintContainer,
    tertiary = MidnightAmber,
    onTertiary = Color(0xFF2C1D04),
    tertiaryContainer = MidnightWarningContainer,
    onTertiaryContainer = MidnightOnWarningContainer,
    background = MidnightBgPrimary,
    onBackground = MidnightTextPrimary,
    surface = MidnightSurfacePrimary,
    onSurface = MidnightTextPrimary,
    surfaceVariant = MidnightSurfaceSecondary,
    onSurfaceVariant = MidnightTextSecondary,
    surfaceContainerLowest = MidnightBgPrimary,
    surfaceContainerLow = MidnightInputSurface,
    surfaceContainer = MidnightSurfacePrimary,
    surfaceContainerHigh = MidnightSurfaceElevated,
    surfaceContainerHighest = MidnightSurfaceHighest,
    outline = MidnightOutline,
    outlineVariant = MidnightDivider,
    error = MidnightRacingRed,
    onError = Color(0xFF3A0A10),
    errorContainer = MidnightErrorContainer,
    onErrorContainer = MidnightOnErrorContainer
)

private val LightColorScheme = lightColorScheme(
    primary = DaylightBluePrimary,
    onPrimary = Color.White,
    primaryContainer = DaylightPrimaryContainer,
    onPrimaryContainer = DaylightOnPrimaryContainer,
    secondary = DaylightMint,
    onSecondary = Color.White,
    secondaryContainer = DaylightMintContainer,
    onSecondaryContainer = DaylightOnMintContainer,
    tertiary = DaylightAmber,
    onTertiary = Color.White,
    tertiaryContainer = DaylightWarningContainer,
    onTertiaryContainer = DaylightOnWarningContainer,
    background = DaylightBgPrimary,
    onBackground = DaylightTextPrimary,
    surface = DaylightSurfacePrimary,
    onSurface = DaylightTextPrimary,
    surfaceVariant = DaylightSurfaceSecondary,
    onSurfaceVariant = DaylightTextSecondary,
    surfaceContainerLowest = DaylightSurfacePrimary,
    surfaceContainerLow = DaylightSurfaceElevated,
    surfaceContainer = DaylightSurfaceSecondary,
    surfaceContainerHigh = DaylightSurfaceHighest,
    surfaceContainerHighest = Color(0xFFD5DFEB),
    outline = DaylightOutline,
    outlineVariant = DaylightDivider,
    error = DaylightRacingRed,
    onError = Color.White,
    errorContainer = DaylightErrorContainer,
    onErrorContainer = DaylightOnErrorContainer
)

val CarCareShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun MyApplicationTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val carCareColors = if (darkTheme) DarkCarCareColors else LightCarCareColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
            }
        }
    }

    CompositionLocalProvider(LocalCarCareColors provides carCareColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = CarCareShapes,
            content = content
        )
    }
}
