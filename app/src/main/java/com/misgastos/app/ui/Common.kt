package com.misgastos.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.misgastos.app.R
import com.misgastos.app.core.Fechas
import com.misgastos.app.core.MovType
import com.misgastos.app.core.Money
import com.misgastos.app.core.Movement
import java.time.LocalDate
import java.time.YearMonth

/** Muestra un aviso abajo; si [onUndo] no es null, con el botón "Deshacer". */
typealias Announce = (message: String, onUndo: (() -> Unit)?) -> Unit

val ScreenPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp)

val CardShape = RoundedCornerShape(22.dp)

/** Tarjeta base: superficie con borde fino. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = CardShape,
        color = Palette.Panel,
        border = BorderStroke(1.dp, Palette.Line),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(padding), content = content)
    }
}

@Composable
fun ScreenTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Palette.Ink, modifier = modifier)
}

@Composable
fun SectionTitle(text: String, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Palette.Ink, modifier = Modifier.weight(1f))
        if (action != null) action()
    }
}

/** Monto con la tipografía de números. */
@Composable
fun MoneyText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Palette.Ink,
    size: TextUnit = 15.sp,
    weight: FontWeight = FontWeight.SemiBold,
    textAlign: TextAlign? = null,
) {
    AutoFitText(text, modifier, color, size, weight, textAlign)
}

/**
 * Una sola línea que se achica hasta caber en el ancho disponible, en vez de partirse o cortarse
 * (montos grandes o letra grande en el teléfono). El interlineado sigue al tamaño: con el
 * interlineado fijo del tema (24 sp) los números de 40 sp o más se cortaban arriba y abajo.
 */
@Composable
fun AutoFitText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Palette.Ink,
    size: TextUnit = 15.sp,
    weight: FontWeight = FontWeight.SemiBold,
    textAlign: TextAlign? = null,
    minScale: Float = 0.35f,
) {
    var scale by remember(text, size) { mutableFloatStateOf(1f) }
    var ready by remember(text, size) { mutableStateOf(false) }
    val fs = size * scale
    Text(
        text,
        color = color,
        fontSize = fs,
        lineHeight = fs * 1.2f,
        fontWeight = weight,
        fontFamily = Grotesk,
        maxLines = 1,
        softWrap = false,
        textAlign = textAlign,
        modifier = modifier.drawWithContent { if (ready) drawContent() },
        onTextLayout = { r ->
            val need = r.multiParagraph.width
            val have = r.size.width.toFloat()
            if (r.didOverflowWidth && need > 0f && scale > minScale) {
                scale = (scale * have / need * 0.97f).coerceAtLeast(minScale)
            } else {
                ready = true
            }
        },
    )
}

@Composable
fun ProgressBar(fraction: Float, color: Color, height: Dp = 6.dp, track: Color = Palette.Panel2) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(track),
    ) {
        val f = fraction.coerceIn(0f, 1f)
        if (f > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(height / 2))
                    .background(color),
            )
        }
    }
}

@Composable
fun SoftText(text: String, modifier: Modifier = Modifier, color: Color = Palette.Soft, size: TextUnit = 13.sp) {
    Text(text, color = color, fontSize = size, modifier = modifier, lineHeight = (size.value * 1.4f).sp)
}

/** Botón redondo de 44 dp con un ícono. */
@Composable
fun RoundIconButton(
    path: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Palette.Soft,
    background: Color = Color.Transparent,
    border: Color? = null,
    enabled: Boolean = true,
    iconSize: Dp = 22.dp,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(22.dp),
        color = background,
        border = border?.let { BorderStroke(1.dp, it) },
        modifier = modifier.size(44.dp).semantics { contentDescription = description },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Glyph(path, if (enabled) color else color.copy(alpha = 0.4f), size = iconSize)
        }
    }
}

/**
 * Campo de monto en reales (para formularios). Avisa con [onValue] cada vez que el texto es un
 * monto válido (vacío = 0). Cambiar [resetKey] vuelve a cargar el texto desde [cents].
 */
@Composable
fun MoneyField(
    label: String?,
    cents: Long,
    resetKey: Any,
    onValue: (Long) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
) {
    var text by remember(resetKey) { mutableStateOf(if (cents == 0L) "" else Money.forInput(cents)) }
    OutlinedTextField(
        value = text,
        onValueChange = { v ->
            text = v
            val c = if (v.isBlank()) 0L else Money.parse(v)
            if (c != null) onValue(c)
        },
        label = if (label != null) { { Text(label) } } else null,
        placeholder = if (placeholder != null) { { Text(placeholder) } } else null,
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

/** ‹ Mes › para cambiar el mes mostrado. */
@Composable
fun MonthSwitcher(month: YearMonth, onMonth: (YearMonth) -> Unit, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton(Ico.CHEV_L, stringResource(R.string.prev_month), { onMonth(month.minusMonths(1)) })
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
        RoundIconButton(Ico.CHEV_R, stringResource(R.string.next_month), { onMonth(month.plusMonths(1)) })
    }
}

/** Selector de opciones excluyentes (pastilla dentro de un riel). */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, colors: List<Color>? = null) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Palette.Panel2)
            .padding(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(42.dp)
                    .then(if (on) Modifier.shadow(1.dp, RoundedCornerShape(12.dp)) else Modifier)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) Palette.Panel else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (on) (colors?.getOrNull(i) ?: Palette.Ink) else Palette.Soft,
                )
            }
        }
    }
}

/** Ficha seleccionable (medio de pago, filtros). */
@Composable
fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit, filled: Boolean = false) {
    val shape = RoundedCornerShape(50)
    val bg = when {
        selected && filled -> Palette.Accent
        selected -> Palette.AccentTint
        else -> Color.Transparent
    }
    Surface(
        shape = shape,
        color = bg,
        border = BorderStroke(1.dp, if (selected) Palette.Accent else Palette.Line),
        modifier = Modifier.clip(shape).clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(
            text,
            color = when {
                selected && filled -> Palette.OnAccent
                selected -> Palette.Ink
                else -> Palette.Soft
            },
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        )
    }
}

/** Fila de movimiento: ícono de categoría, motivo, categoría · medio y monto. */
@Composable
fun MovementItem(m: Movement, showDate: Boolean, last: Boolean, onClick: () -> Unit) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryIcon(m.category)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    m.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Palette.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    (if (m.isFromRecurring) "↻ " else "") + "${m.category.label} · ${m.medioLabel}",
                    color = Palette.Soft,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                MoneyText(m.signedAmount, color = if (m.type == MovType.IN) Palette.Income else Palette.Ink)
                val tag = when {
                    !m.category.countsAsExpense -> stringResource(R.string.not_expense)
                    showDate -> whenLabel(m.date)
                    else -> null
                }
                if (tag != null) Text(tag, fontSize = 11.5.sp, color = Palette.Soft)
            }
        }
        if (!last) HorizontalDivider(color = Palette.Line, thickness = 1.dp)
    }
}

@Composable
fun whenLabel(d: LocalDate): String {
    val today = LocalDate.now()
    return when (d) {
        today -> stringResource(R.string.today)
        today.minusDays(1) -> stringResource(R.string.yesterday)
        else -> "${d.dayOfMonth} ${Fechas.mes(d.monthValue).take(3)}"
    }
}

/** Botón principal ancho. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Palette.Accent, contentColor = Palette.OnAccent),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = modifier,
    ) { Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
}

/** Botón secundario con borde. */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Palette.Line),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Palette.Panel2, contentColor = Palette.Ink),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        modifier = modifier,
    ) { Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
}
