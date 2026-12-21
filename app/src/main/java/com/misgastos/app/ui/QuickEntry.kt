package com.misgastos.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.misgastos.app.R
import com.misgastos.app.core.Category
import com.misgastos.app.core.Medio
import com.misgastos.app.core.MovType
import com.misgastos.app.core.Money
import com.misgastos.app.core.Movement
import com.misgastos.app.core.ParseResult
import com.misgastos.app.core.Parser
import com.misgastos.app.data.Repo
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.delay

/**
 * Registro rápido: Salió (−) / Entró (+), monto, motivo, de dónde sale o adónde entra
 * la plata y categoría (se deduce del motivo; se puede cambiar).
 * Lo usan la pantalla principal y la ventanita que abre el widget.
 */
@Composable
fun QuickEntry(
    autoFocus: Boolean,
    onAdded: (Movement) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val config by Repo.config.collectAsState()

    var type by remember { mutableStateOf(MovType.OUT) }
    // TextFieldValue (y no String): al vaciarlo también se corta la palabra que el teclado
    // estaba "componiendo", así el último monto no reaparece después de Agregar.
    var amount by remember { mutableStateOf(TextFieldValue("")) }
    var motivo by remember { mutableStateOf(TextFieldValue("")) }
    var medio by remember { mutableStateOf(config.medio) }
    var manualCategory by remember { mutableStateOf<Category?>(null) }
    var categoryMenu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val amountFocus = remember { FocusRequester() }
    val motivoFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    val autoCategory = remember(motivo.text, type) { Parser.categorize(motivo.text, type) }
    val category = manualCategory?.takeIf { it.type == type } ?: autoCategory

    val errAmount = stringResource(R.string.err_amount)

    fun setType(t: MovType) {
        if (t != type) {
            type = t
            manualCategory = null
        }
    }

    fun submit() {
        val raw = amount.text.trim()
        var cents = Money.parse(raw)
        var date = LocalDate.now()
        var note = motivo.text.trim()
        var cat = category
        var md = medio
        var t = type
        // Compatibilidad: si escribieron la línea completa en el monto ("18/12 -45 pan nubank").
        if (cents == null && raw.isNotEmpty()) {
            val sign = if (type == MovType.IN) "+" else "-"
            val line = if (raw.startsWith("+") || raw.startsWith("-")) raw else "$sign$raw"
            val r = Parser.parseLine("$line $note", date, medio)
            if (r is ParseResult.Ok) {
                cents = r.entry.cents; date = r.entry.date; note = r.entry.note
                cat = manualCategory ?: r.entry.category; md = r.entry.medio; t = r.entry.type
            }
        }
        if (cents == null || cents <= 0L) {
            error = errAmount
            runCatching { amountFocus.requestFocus() }
            return
        }
        val m = Movement(
            id = UUID.randomUUID().toString(),
            type = t,
            cents = cents,
            category = if (cat.type == t) cat else Category.default(t),
            date = date,
            note = note.take(120),
            ts = System.currentTimeMillis(),
            medio = md,
        )
        Repo.upsert(context, m)
        if (config.medio != md) Repo.updateConfig(context) { it.copy(medio = md) }
        amount = TextFieldValue("", TextRange.Zero)
        motivo = TextFieldValue("", TextRange.Zero)
        manualCategory = null
        error = null
        runCatching { amountFocus.requestFocus() }
        onAdded(m)
    }

    LaunchedEffect(Unit) {
        if (autoFocus) {
            delay(150)
            runCatching { amountFocus.requestFocus() }
            keyboard?.show()
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Salió / Entró
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SignButton("− " + stringResource(R.string.type_out), type == MovType.OUT, Palette.Ink, Modifier.weight(1f)) {
                setType(MovType.OUT)
            }
            SignButton("+ " + stringResource(R.string.type_in), type == MovType.IN, Palette.Income, Modifier.weight(1f)) {
                setType(MovType.IN)
            }
        }

        // Monto y motivo
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = amount,
                onValueChange = { v ->
                    // Escribir "-" o "+" delante también elige Salió / Entró.
                    val txt = v.text
                    when {
                        txt.startsWith("-") || txt.startsWith("\u2212") -> {
                            setType(MovType.OUT); amount = TextFieldValue(txt.drop(1), TextRange(txt.length - 1))
                        }
                        txt.startsWith("+") -> {
                            setType(MovType.IN); amount = TextFieldValue(txt.drop(1), TextRange(txt.length - 1))
                        }
                        else -> amount = v
                    }
                    error = null
                },
                modifier = Modifier.weight(0.42f).focusRequester(amountFocus),
                label = { Text(stringResource(R.string.amount_label)) },
                prefix = { Text(if (type == MovType.IN) "+ " else "− ") },
                singleLine = true,
                isError = error != null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { runCatching { motivoFocus.requestFocus() } }),
            )
            OutlinedTextField(
                value = motivo,
                onValueChange = { motivo = TextFieldValue(it.text.take(120), it.selection, it.composition) },
                modifier = Modifier.weight(0.58f).focusRequester(motivoFocus),
                label = { Text(stringResource(R.string.motivo_label)) },
                placeholder = { Text(stringResource(if (type == MovType.IN) R.string.motivo_hint_in else R.string.motivo_hint_out)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }

        // De dónde sale / adónde entra
        SoftText(stringResource(if (type == MovType.IN) R.string.medio_in else R.string.medio_out))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Medio.entries
                .filter { type == MovType.OUT || !it.isCredit } // a la tarjeta de crédito no "entra" plata
                .forEach { md ->
                    ChoiceChip(md.label, selected = md == medio) { medio = md }
                }
        }

        // Categoría + Agregar
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                TextButton(onClick = { categoryMenu = true }, contentPadding = PaddingValues(horizontal = 4.dp)) {
                    Text(
                        "${stringResource(R.string.category_label)}: ${category.label} ▾",
                        maxLines = 1,
                    )
                }
                DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                    Category.forType(type).forEach { c ->
                        DropdownMenuItem(text = { Text(c.label) }, onClick = { manualCategory = c; categoryMenu = false })
                    }
                }
            }
            Button(onClick = { submit() }) { Text(stringResource(R.string.add)) }
        }
    }

    // Si eligieron crédito y pasan a "Entró", volver a un medio válido.
    LaunchedEffect(type) {
        if (type == MovType.IN && medio.isCredit) medio = Medio.NUBANK
    }
}

@Composable
private fun SignButton(text: String, selected: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Surface(
        shape = shape,
        color = if (selected) Palette.Panel2 else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) color else Palette.Line),
        modifier = modifier.clip(shape).clickable(onClick = onClick),
    ) {
        Text(
            text,
            color = if (selected) color else Palette.Soft,
            fontSize = 15.sp,
            modifier = Modifier.padding(vertical = 9.dp).fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Surface(
        shape = shape,
        color = if (selected) Palette.Accent else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) Palette.Accent else Palette.Line),
        modifier = Modifier.clip(shape).clickable(onClick = onClick),
    ) {
        Text(
            text,
            color = if (selected) Palette.OnAccent else Palette.Ink,
            fontSize = 13.sp,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        )
    }
}
