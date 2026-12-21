package com.misgastos.app.ui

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.misgastos.app.R
import com.misgastos.app.core.Fechas
import com.misgastos.app.core.MovType
import com.misgastos.app.core.Money
import com.misgastos.app.core.Movement
import com.misgastos.app.data.Repo
import java.time.YearMonth

/** Muestra un aviso abajo; si [onUndo] no es null, con el botón "Deshacer". */
typealias Announce = (message: String, onUndo: (() -> Unit)?) -> Unit

val ScreenPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp)

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun SectionTitle(text: String, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        if (action != null) action()
    }
}

@Composable
fun ProgressBar(fraction: Float, color: Color, height: Dp = 10.dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(5.dp))
            .background(Palette.Panel2),
    ) {
        val f = fraction.coerceIn(0f, 1f)
        if (f > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(5.dp))
                    .background(color),
            )
        }
    }
}

@Composable
fun SoftText(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, color = color, fontSize = 13.sp, modifier = modifier)
}

/**
 * Campo de monto en reales. Avisa con [onValue] cada vez que el texto es un monto válido
 * (vacío = 0). Cambiar [resetKey] vuelve a cargar el texto desde [cents].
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
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}

/** Título, selector de mes y registro rápido: arriba de Resumen y de Movimientos. */
@Composable
fun HeaderBlock(
    month: YearMonth,
    onMonth: (YearMonth) -> Unit,
    announce: Announce,
    openEditor: (Movement?) -> Unit,
) {
    val context = LocalContext.current
    Column {
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Medium,
        )
        MonthNav(month, onPrev = { onMonth(month.minusMonths(1)) }, onNext = { onMonth(month.plusMonths(1)) })
        Panel(Modifier.padding(top = 12.dp)) {
            QuickEntry(
                autoFocus = false,
                onAdded = { m ->
                    onMonth(YearMonth.from(m.date))
                    announce(context.getString(R.string.added, m.signedAmount, m.category.label)) {
                        Repo.remove(context, m.id)
                    }
                },
            )
            TextButton(onClick = { openEditor(null) }) {
                Text(stringResource(R.string.full_form))
            }
        }
    }
}

@Composable
private fun MonthNav(month: YearMonth, onPrev: () -> Unit, onNext: () -> Unit) {
    val prevLabel = stringResource(R.string.prev_month)
    val nextLabel = stringResource(R.string.next_month)
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = onPrev,
            modifier = Modifier.size(48.dp).semantics { contentDescription = prevLabel },
            contentPadding = PaddingValues(0.dp),
        ) { Text("‹", fontSize = 26.sp) }
        Text(
            text = "${Fechas.mesCapitalizado(month.monthValue)} ${month.year}",
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Medium,
        )
        TextButton(
            onClick = onNext,
            modifier = Modifier.size(48.dp).semantics { contentDescription = nextLabel },
            contentPadding = PaddingValues(0.dp),
        ) { Text("›", fontSize = 26.sp) }
    }
}

@Composable
fun StatCard(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            SoftText(label)
            Text(value, color = color, fontSize = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

@Composable
fun MovementRow(m: Movement, onClick: () -> Unit) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(m.title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    (if (m.isFromRecurring) "🔁 " else "") + "${m.category.label} · ${m.medio.label}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                m.signedAmount,
                color = if (m.type == MovType.IN) Palette.Income else Palette.Ink,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    }
}
