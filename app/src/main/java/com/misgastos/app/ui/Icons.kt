package com.misgastos.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.misgastos.app.core.Category

/** Íconos de trazo, dibujados sobre una grilla de 24×24 (mismo trazado que el prototipo). */
object Ico {
    const val HOME = "M3 10.5 12 3l9 7.5V20a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"
    const val CART = "M3 4h2l2.4 11.2a1 1 0 0 0 1 .8h9.2a1 1 0 0 0 1-.8L20 8H6.2 M10 20a1 1 0 1 0-2 0 1 1 0 0 0 2 0 M18 20a1 1 0 1 0-2 0 1 1 0 0 0 2 0"
    const val BUS = "M6 17V6a3 3 0 0 1 3-3h6a3 3 0 0 1 3 3v11z M6 11h12 M8 17v3 M16 17v3 M9 14h.01 M15 14h.01"
    const val CAP = "M2 9l10-5 10 5-10 5z M6 11v5c0 1.5 2.7 3 6 3s6-1.5 6-3v-5 M22 9v6"
    const val HEART = "M20.8 6.6a5 5 0 0 0-8.8-2.3A5 5 0 0 0 3.2 6.6c-.9 3.6 2.6 7.3 8.8 12.4 6.2-5.1 9.7-8.8 8.8-12.4z"
    const val BOLT = "M13 2 4 14h7l-1 8 9-12h-7z"
    const val BAG = "M6 8h12l-1 13H7z M9 8V6a3 3 0 0 1 6 0v2"
    const val PLAY = "M3 5h18v12H3z M10 8.5v5l4.5-2.5z M8 21h8"
    const val BANK = "M3 10h18 M12 3l9 5H3z M5 10v8 M9.5 10v8 M14.5 10v8 M19 10v8 M3 21h18"
    const val CARD = "M2 6h20v12H2z M2 10h20 M6 15h4"
    const val BOX = "M3 7l9-4 9 4v10l-9 4-9-4z M3 7l9 4 9-4 M12 11v10"
    const val BRIEF = "M3 7h18v13H3z M8 7V5a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2 M3 13h18"
    const val SHIELD = "M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z"
    const val SHIELD_OK = "M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z M9 12l2 2 4-4"
    const val COINS = "M12 2a10 10 0 1 0 0 20 10 10 0 1 0 0-20 M15 8.5c-.6-1-1.7-1.5-3-1.5-1.7 0-3 .9-3 2.2 0 3 6 1.6 6 4.6 0 1.3-1.3 2.2-3 2.2-1.3 0-2.5-.6-3-1.5 M12 5.5V7 M12 17v1.5"

    const val LIST = "M8 6h13 M8 12h13 M8 18h13 M3.5 6h.01 M3.5 12h.01 M3.5 18h.01"
    const val CALENDAR = "M4 5h16v16H4z M4 10h16 M9 3v4 M15 3v4"
    const val SLIDERS = "M4 7h9 M17 7h3 M4 17h3 M11 17h9 M15 5v4 M9 15v4"
    const val PLUS = "M12 5v14 M5 12h14"
    const val CHEV_L = "M15 18l-6-6 6-6"
    const val CHEV_R = "M9 18l6-6-6-6"
    const val SUN = "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z M12 2v2 M12 20v2 M4.9 4.9l1.4 1.4 M17.7 17.7l1.4 1.4 M2 12h2 M20 12h2 M4.9 19.1l1.4-1.4 M17.7 6.3l1.4-1.4"
    const val MOON = "M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5z"
    const val ARROW_UP = "M12 19V5 M5 12l7-7 7 7"
    const val ARROW_DOWN = "M12 5v14 M19 12l-7 7-7-7"
    const val BACKSPACE = "M9 5h11v14H9l-6-7z M13 9l5 6 M18 9l-5 6"
    const val SEARCH = "M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14z M20 20l-4-4"
    const val CLIPBOARD = "M9 4h6v3H9z M9 5H6v16h12V5h-3 M9 12h6 M9 16h4"
    const val CLOUD = "M7 18a4.5 4.5 0 0 1-.6-9A6 6 0 0 1 18 8.5a4.5 4.5 0 0 1-1 9.5z"
    const val FILE = "M6 3h8l4 4v14H6z M14 3v4h4 M9 13h6 M9 17h6"
    const val REPEAT = "M17 2l4 4-4 4 M3 11V9a3 3 0 0 1 3-3h15 M7 22l-4-4 4-4 M21 13v2a3 3 0 0 1-3 3H3"
    const val ALERT = "M12 3l10 18H2z M12 10v4 M12 17.5h.01"
}

/** Matices para los íconos de categoría: [0] para oscuro, [1] para claro. */
private object Hues {
    val teal = Color(0xFF4FD1C5) to Color(0xFF0B7D74)
    val blue = Color(0xFF7DB2FF) to Color(0xFF2563B8)
    val violet = Color(0xFFB4A6FF) to Color(0xFF5B48C2)
    val amber = Color(0xFFF2C46D) to Color(0xFF9A5B05)
    val coral = Color(0xFFFF9A8A) to Color(0xFFC2311F)
    val green = Color(0xFF7EE0A1) to Color(0xFF15803D)
    val pink = Color(0xFFF7A1CF) to Color(0xFFB0306F)
    val slate = Color(0xFFAAB8CC) to Color(0xFF56657C)
}

class CatLook(val path: String, val short: String, private val hue: Pair<Color, Color>) {
    fun color(dark: Boolean): Color = if (dark) hue.first else hue.second
    fun tint(dark: Boolean): Color = color(dark).copy(alpha = if (dark) 0.15f else 0.11f)
}

fun lookOf(c: Category): CatLook = when (c) {
    Category.ALQUILER -> CatLook(Ico.HOME, "Alquiler", Hues.violet)
    Category.SUPERMERCADO -> CatLook(Ico.CART, "Súper", Hues.green)
    Category.TRANSPORTE -> CatLook(Ico.BUS, "Transporte", Hues.blue)
    Category.EDUCACION -> CatLook(Ico.CAP, "Educación", Hues.amber)
    Category.SALUD -> CatLook(Ico.HEART, "Salud", Hues.coral)
    Category.SERVICIOS -> CatLook(Ico.BOLT, "Servicios", Hues.amber)
    Category.COMPRAS -> CatLook(Ico.BAG, "Compras", Hues.pink)
    Category.SUSCRIPCIONES -> CatLook(Ico.PLAY, "Suscripc.", Hues.violet)
    Category.DEUDAS -> CatLook(Ico.BANK, "Deudas", Hues.coral)
    Category.PAGO_TARJETA -> CatLook(Ico.CARD, "Pago tarjeta", Hues.blue)
    Category.OTROS -> CatLook(Ico.BOX, "Otros", Hues.slate)
    Category.TRABAJO -> CatLook(Ico.BRIEF, "Trabajo", Hues.teal)
    Category.SEGURO -> CatLook(Ico.SHIELD, "Seguro", Hues.blue)
    Category.OTROS_IN -> CatLook(Ico.COINS, "Otros", Hues.green)
    Category.MOVER_SALE, Category.MOVER_ENTRA -> CatLook(Ico.REPEAT, "Entre cuentas", Hues.slate)
}

/** Dibuja un ícono de trazo. */
@Composable
fun Glyph(path: String, color: Color, modifier: Modifier = Modifier, size: Dp = 22.dp, stroke: Float = 1.9f) {
    val p = remember(path) { PathParser().parsePathString(path).toPath() }
    Canvas(modifier.size(size)) {
        val k = this.size.minDimension / 24f
        scale(k, k, pivot = Offset.Zero) {
            drawPath(p, color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Ícono de categoría en un cuadrado redondeado con su color de fondo suave. */
@Composable
fun CategoryIcon(category: Category, box: Dp = 42.dp, icon: Dp = 21.dp) {
    val dark = LocalAppColors.current.dark
    val look = lookOf(category)
    Box(
        Modifier.size(box).background(look.tint(dark), RoundedCornerShape(box / 3)),
        contentAlignment = Alignment.Center,
    ) { Glyph(look.path, look.color(dark), size = icon) }
}

/** Ícono cualquiera en un cuadrado con fondo suave. */
@Composable
fun TintedIcon(path: String, color: Color, tint: Color, box: Dp = 40.dp, icon: Dp = 20.dp) {
    Box(
        Modifier.size(box).background(tint, RoundedCornerShape(box / 3)),
        contentAlignment = Alignment.Center,
    ) { Glyph(path, color, size = icon) }
}
