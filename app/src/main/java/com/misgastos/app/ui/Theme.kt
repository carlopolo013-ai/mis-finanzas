package com.misgastos.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object Palette {
    val Bg = Color(0xFF1A0F1F)
    val Panel = Color(0xFF25172D)
    val Panel2 = Color(0xFF31203B)
    val Line = Color(0xFF3D2A49)
    val Soft = Color(0xFFC9BCD3)
    val Rose = Color(0xFFFF8FA3)
    val Dusk = Color(0xFF8F7AA8)
    val Mint = Color(0xFF9FE3C4)
    val OnRose = Color(0xFF2A0D18)
}

private val scheme = darkColorScheme(
    primary = Palette.Rose,
    onPrimary = Palette.OnRose,
    secondary = Palette.Dusk,
    background = Palette.Bg,
    onBackground = Color.White,
    surface = Palette.Panel,
    onSurface = Color.White,
    surfaceVariant = Palette.Panel2,
    onSurfaceVariant = Palette.Soft,
    outline = Palette.Line,
    outlineVariant = Palette.Line,
    error = Palette.Rose,
    inverseSurface = Color.White,
    inverseOnSurface = Palette.Bg,
    inversePrimary = Palette.OnRose,
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
