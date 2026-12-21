package com.misgastos.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.misgastos.app.R
import com.misgastos.app.core.ThemeMode
import com.misgastos.app.data.Repo

/** Texto general. */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

/** Montos: números anchos y fáciles de leer de un vistazo. */
val Grotesk = FontFamily(
    Font(R.font.grotesk_medium, FontWeight.Medium),
    Font(R.font.grotesk_semibold, FontWeight.SemiBold),
)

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
    val nav: Color,
    val sheet: Color,
    val accentTint: Color,
    val warnTint: Color,
    val toastBg: Color,
    val toastInk: Color,
    val toastAction: Color,
)

/** Océano: azul noche con acento turquesa; el coral queda solo para alertas. */
val OceanDark = AppColors(
    dark = true,
    bg = Color(0xFF0B1422),
    panel = Color(0xFF131F33),
    panel2 = Color(0xFF1B2A43),
    line = Color(0xFF24365A),
    ink = Color(0xFFEEF3FA),
    soft = Color(0xFF9AABC4),
    accent = Color(0xFF4FD1C5),
    onAccent = Color(0xFF04211E),
    income = Color(0xFF7EE0A1),
    alert = Color(0xFFFF8A7A),
    bar = Color(0xFF4A6FA5),
    warn = Color(0xFFF2C46D),
    nav = Color(0xFF0F1A2B),
    sheet = Color(0xFF0F1A2B),
    accentTint = Color(0x244FD1C5),
    warnTint = Color(0x26F2C46D),
    toastBg = Color(0xFFEEF3FA),
    toastInk = Color(0xFF0B1422),
    toastAction = Color(0xFF0B7D74),
)

/** Océano claro: mismos significados, con tonos más oscuros para que se lean sobre blanco. */
val OceanLight = AppColors(
    dark = false,
    bg = Color(0xFFF2F5F9),
    panel = Color(0xFFFFFFFF),
    panel2 = Color(0xFFE6ECF4),
    line = Color(0xFFD8E0EB),
    ink = Color(0xFF0B1422),
    soft = Color(0xFF56657C),
    accent = Color(0xFF0B7D74),
    onAccent = Color(0xFFFFFFFF),
    income = Color(0xFF15803D),
    alert = Color(0xFFC2311F),
    bar = Color(0xFF7FA3D6),
    warn = Color(0xFF9A5B05),
    nav = Color(0xFFFFFFFF),
    sheet = Color(0xFFF2F5F9),
    accentTint = Color(0x1A0B7D74),
    warnTint = Color(0x1A9A5B05),
    toastBg = Color(0xFF0B1422),
    toastInk = Color(0xFFEEF3FA),
    toastAction = Color(0xFF4FD1C5),
)

/** La tarjeta principal de Inicio es igual en los dos temas: ancla visual de la app. */
object Hero {
    val Bg = Color(0xFF0F3346)
    val Ink = Color(0xFFF2F7FB)
    val Soft = Color(0xFFA8C3D2)
    val In = Color(0xFF8BE8AE)
    val Out = Color(0xFFFFA294)
    val Ring = Color(0xFF4FD1C5)
    val Pill = Color(0x12FFFFFF)
    val Track = Color(0x1FFFFFFF)
}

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
    val Nav: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.nav
    val Sheet: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.sheet
    val AccentTint: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.accentTint
    val WarnTint: Color @Composable @ReadOnlyComposable get() = LocalAppColors.current.warnTint
}

private fun TextStyle.inter() = copy(fontFamily = Inter)

private val AppTypography: Typography = Typography().let { t ->
    Typography(
        displayLarge = t.displayLarge.inter(),
        displayMedium = t.displayMedium.inter(),
        displaySmall = t.displaySmall.inter(),
        headlineLarge = t.headlineLarge.inter(),
        headlineMedium = t.headlineMedium.inter(),
        headlineSmall = t.headlineSmall.inter(),
        titleLarge = t.titleLarge.inter(),
        titleMedium = t.titleMedium.inter(),
        titleSmall = t.titleSmall.inter(),
        bodyLarge = t.bodyLarge.inter(),
        bodyMedium = t.bodyMedium.inter(),
        bodySmall = t.bodySmall.inter(),
        labelLarge = t.labelLarge.inter(),
        labelMedium = t.labelMedium.inter(),
        labelSmall = t.labelSmall.inter(),
    )
}

/** true si la app se ve en oscuro con la configuración actual. */
@Composable
fun isAppDark(): Boolean {
    val config by Repo.config.collectAsState()
    return when (config.theme) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val dark = isAppDark()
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
            inverseSurface = c.toastBg, inverseOnSurface = c.toastInk, inversePrimary = c.toastAction,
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
            inverseSurface = c.toastBg, inverseOnSurface = c.toastInk, inversePrimary = c.toastAction,
        )
    }
    CompositionLocalProvider(LocalAppColors provides c) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
    }
}
