package com.misgastos.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.misgastos.app.core.ThemeMode
import com.misgastos.app.data.Repo

/** Colores de la app según su significado (no según el tono). */
data class AppColors(
    val dark: Boolean,
    val bg: Color,
    val panel: Color,
    val panel2: Color,
    val line: Color,
    val ink: Color,
    val soft: Color,
    val accent: Color,
    val onAccent: Color,
    val income: Color,
    val alert: Color,
    val bar: Color,
    val warn: Color,
)

/** Océano: azul noche con acento turquesa; el coral queda solo para alertas. */
val OceanDark = AppColors(
    dark = true,
    bg = Color(0xFF0D1624),
    panel = Color(0xFF15223A),
    panel2 = Color(0xFF1E2E4A),
    line = Color(0xFF26385A),
    ink = Color(0xFFF2F6FC),
    soft = Color(0xFF9FB0C8),
    accent = Color(0xFF4FD1C5),
    onAccent = Color(0xFF062421),
    income = Color(0xFF7EE0A1),
    alert = Color(0xFFFF8A7A),
    bar = Color(0xFF4A6FA5),
    warn = Color(0xFFF2C46D),
)

/** Océano claro: mismos significados, con tonos más oscuros para que se lean sobre blanco. */
val OceanLight = AppColors(
    dark = false,
    bg = Color(0xFFF3F6FA),
    panel = Color(0xFFFFFFFF),
    panel2 = Color(0xFFE3EAF3),
    line = Color(0xFFD5DEEA),
    ink = Color(0xFF0D1624),
    soft = Color(0xFF5B6B82),
    accent = Color(0xFF0F8F84),
    onAccent = Color(0xFFFFFFFF),
    income = Color(0xFF15803D),
    alert = Color(0xFFDC2626),
    bar = Color(0xFF7FA3D6),
    warn = Color(0xFFB7791F),
)

val LocalAppColors = staticCompositionLocalOf { OceanDark }

/** Acceso corto a los colores del tema actual dentro de un @Composable. */
object Palette {
    val Bg: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.bg
    val Panel: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.panel
    val Panel2: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.panel2
    val Line: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.line
    val Ink: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.ink
    val Soft: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.soft
    val Accent: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.accent
    val OnAccent: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.onAccent
    val Income: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.income
    val Alert: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.alert
    val Bar: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.bar
    val Warn: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.warn
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val config by Repo.config.collectAsState()
    val dark = when (config.theme) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val c = if (dark) OceanDark else OceanLight
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.accent, onPrimary = c.onAccent, secondary = c.bar,
            background = c.bg, onBackground = c.ink,
            surface = c.panel, onSurface = c.ink,
            surfaceVariant = c.panel2, onSurfaceVariant = c.soft,
            surfaceContainerLowest = c.bg, surfaceContainerLow = c.panel, surfaceContainer = c.panel,
            surfaceContainerHigh = c.panel2, surfaceContainerHighest = c.panel2,
            surfaceBright = c.panel2, surfaceDim = c.bg,
            outline = c.line, outlineVariant = c.line, error = c.alert,
            inverseSurface = c.ink, inverseOnSurface = c.bg, inversePrimary = c.onAccent,
        )
    } else {
        lightColorScheme(
            primary = c.accent, onPrimary = c.onAccent, secondary = c.bar,
            background = c.bg, onBackground = c.ink,
            surface = c.panel, onSurface = c.ink,
            surfaceVariant = c.panel2, onSurfaceVariant = c.soft,
            surfaceContainerLowest = c.panel, surfaceContainerLow = c.panel, surfaceContainer = c.panel,
            surfaceContainerHigh = c.panel, surfaceContainerHighest = c.panel2,
            surfaceBright = c.panel, surfaceDim = c.panel2,
            outline = c.line, outlineVariant = c.line, error = c.alert,
            inverseSurface = c.ink, inverseOnSurface = c.panel, inversePrimary = c.accent,
        )
    }
    CompositionLocalProvider(LocalAppColors provides c) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
