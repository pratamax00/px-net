package com.pratamax.pxnet.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

@Immutable
data class PxPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val sheetBg: Color,
    val navBarBg: Color,
    val border: Color,
    val divider: Color,
    val primary: Color,
    val onPrimary: Color,
    val warning: Color,
    val runningGreen: Color,
    val runningBorder: Color,
    val destructive: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val badgeIdleBg: Color,
    val badgeIdleFg: Color
)

private val AmoledPalette = PxPalette(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF141414),
    surfaceElevated = Color(0xFF1F1F1F),
    sheetBg = Color(0xFF121212),
    navBarBg = Color(0xFF0A0A0A),
    border = Color(0xFF262626),
    divider = Color(0xFF222222),
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    warning = Color(0xFFF59E0B),
    runningGreen = Color(0xFF22C55E),
    runningBorder = Color(0xFF1F3D2B),
    destructive = Color(0xFFEF4444),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA3A3A3),
    textMuted = Color(0xFF737373),
    badgeIdleBg = Color(0xFF242424),
    badgeIdleFg = Color(0xFFD4D4D4)
)

private val DarkPalette = PxPalette(
    isDark = true,
    background = Color(0xFF0F1115),
    surface = Color(0xFF181B22),
    surfaceElevated = Color(0xFF232732),
    sheetBg = Color(0xFF161920),
    navBarBg = Color(0xFF13161C),
    border = Color(0xFF2C313E),
    divider = Color(0xFF262B36),
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF0F1115),
    warning = Color(0xFFF59E0B),
    runningGreen = Color(0xFF22C55E),
    runningBorder = Color(0xFF1F4B32),
    destructive = Color(0xFFEF4444),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFA1A8B8),
    textMuted = Color(0xFF70788A),
    badgeIdleBg = Color(0xFF282D3A),
    badgeIdleFg = Color(0xFFD8DEE9)
)

private val LightPalette = PxPalette(
    isDark = false,
    background = Color(0xFFF8FAFC),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF1F5F9),
    sheetBg = Color(0xFFFFFFFF),
    navBarBg = Color(0xFFFFFFFF),
    border = Color(0xFFE2E8F0),
    divider = Color(0xFFE2E8F0),
    primary = Color(0xFF0F172A),
    onPrimary = Color(0xFFFFFFFF),
    warning = Color(0xFFD97706),
    runningGreen = Color(0xFF16A34A),
    runningBorder = Color(0xFF86EFAC),
    destructive = Color(0xFFDC2626),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B),
    badgeIdleBg = Color(0xFFE2E8F0),
    badgeIdleFg = Color(0xFF334155)
)

val LocalPxColors = staticCompositionLocalOf { AmoledPalette }

object PxColors {
    val IsDark: Boolean @Composable @ReadOnlyComposable get() = LocalPxColors.current.isDark
    val Background: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.background
    val Surface: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.surface
    val SurfaceElevated: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.surfaceElevated
    val SheetBg: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.sheetBg
    val NavBarBg: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.navBarBg
    val Border: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.border
    val Divider: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.divider
    val Primary: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.primary
    val OnPrimary: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.onPrimary
    val Warning: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.warning
    val RunningGreen: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.runningGreen
    val RunningBorder: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.runningBorder
    val Destructive: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.destructive
    val TextPrimary: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.textPrimary
    val TextSecondary: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.textSecondary
    val TextMuted: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.textMuted
    val BadgeIdleBg: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.badgeIdleBg
    val BadgeIdleFg: Color @Composable @ReadOnlyComposable get() = LocalPxColors.current.badgeIdleFg
}

private val PxTypography = Typography(
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun PxNetTheme(
    themeMode: String = "AMOLED",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val palette = when (themeMode.uppercase()) {
        "LIGHT" -> LightPalette
        "DARK" -> DarkPalette
        "SYSTEM" -> if (systemDark) DarkPalette else LightPalette
        else -> AmoledPalette
    }

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.destructive
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.destructive
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !palette.isDark
                controller.isAppearanceLightNavigationBars = !palette.isDark
            }
        }
    }

    CompositionLocalProvider(LocalPxColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PxTypography,
            content = content
        )
    }
}
