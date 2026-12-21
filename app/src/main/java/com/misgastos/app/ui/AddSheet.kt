package com.misgastos.app.ui

import android.content.ClipDescription
import android.content.ClipboardManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.misgastos.app.R
import com.misgastos.app.core.AmountInput
import com.misgastos.app.core.Category
import com.misgastos.app.core.Medio
import com.misgastos.app.core.MovType
import com.misgastos.app.core.Movement
import com.misgastos.app.core.ParseResult
import com.misgastos.app.core.Parser
import com.misgastos.app.core.Pix
import com.misgastos.app.data.Repo
import java.time.LocalDate
import java.util.UUID

/**
 * Registro rápido con teclado propio: Salió / Entró, monto, motivo, categoría (se sugiere
 * por el motivo), medio de pago. "Pegar" (mantener pulsado el monto o el ícono) lee un
 * monto copiado. Lo usan la hoja de la app y la ventanita del widget.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AddSheetContent(
    onAdded: (Movement) -> Unit,
    onMoreOptions: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val config by Repo.config.collectAsState()
    val dark = LocalAppColors.current.dark
    val haptic = LocalHapticFeedback.current
    val focus = LocalFocusManager.current

    var type by remember { mutableStateOf(MovType.OUT) }
    var amount by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf("") }
    var medio by remember { mutableStateOf(config.medio) }
    var pix by remember { mutableStateOf(false) }
    var manualCategory by remember { mutableStateOf<Category?>(null) }
    var hint by remember { mutableStateOf<Int?>(null) }

    val autoCategory = remember(motivo, type) {
        if (motivo.isBlank()) null else Parser.categorize(motivo, type).takeIf { it != Category.default(type) }
    }
    val category: Category? = manualCategory?.takeIf { it.type == type } ?: autoCategory

    val clipboard = remember { context.getSystemService(ClipboardManager::class.java) }
    // Solo mira el tipo de lo copiado (no lo lee): así Android no avisa "pegó del portapapeles".
    val canPaste = remember {
        runCatching {
            clipboard.hasPrimaryClip() && clipboard.primaryClipDescription?.let {
                it.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) || it.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)
            } == true
        }.getOrDefault(false)
    }

    fun setType(t: MovType) {
        if (t == type) return
        type = t
        if (manualCategory?.type != t) manualCategory = null
        if (t == MovType.IN && medio.isCredit) medio = Medio.NUBANK
    }

    fun paste() {
        val text = runCatching { clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString() }
            .getOrNull()?.trim().orEmpty()
        if (text.isEmpty()) { hint = R.string.paste_empty; return }
        val signed = text.firstOrNull()?.let { it == '-' || it == '+' || it == '\u2212' } == true
        if (signed) {
            val r = Parser.parseLine(text.replace('\u2212', '-'), LocalDate.now(), medio)
            if (r is ParseResult.Ok) {
                setType(r.entry.type)
                amount = AmountInput.fromCents(r.entry.cents)
                if (r.entry.note.isNotBlank()) motivo = r.entry.note.take(120)
                medio = r.entry.medio
                pix = r.entry.pix
                manualCategory = null
                hint = R.string.paste_ok
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                return
            }
        }
        val cents = AmountInput.parsePasted(text)
        if (cents == null) { hint = R.string.paste_no_number; return }
        if (text.startsWith("-") || text.startsWith("\u2212")) setType(MovType.OUT)
        if (text.startsWith("+")) setType(MovType.IN)
        amount = AmountInput.fromCents(cents)
        hint = R.string.paste_ok
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun submit() {
        val cents = AmountInput.toCents(amount)
        if (cents <= 0L) { hint = R.string.need_amount; return }
        val md = if (type == MovType.IN && medio.isCredit) Medio.NUBANK else medio
        val m = Movement(
            id = UUID.randomUUID().toString(),
            type = type,
            cents = cents,
            category = category ?: Category.default(type),
            date = LocalDate.now(),
            note = motivo.trim().take(120),
            ts = System.currentTimeMillis(),
            medio = md,
            pix = pix && md != Medio.EFECTIVO,
        )
        Repo.upsert(context, m)
        if (config.medio != md) Repo.updateConfig(context) { it.copy(medio = md) }
        amount = ""
        motivo = ""
        manualCategory = null
        pix = false
        hint = null
        focus.clearFocus()
        onAdded(m)
    }

    val typeColor = if (type == MovType.OUT) Palette.Alert else Palette.Income

    Column(modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Segmented(
            options = listOf("↓ " + stringResource(R.string.type_out), "↑ " + stringResource(R.string.type_in)),
            selected = if (type == MovType.OUT) 0 else 1,
            onSelect = { setType(if (it == 0) MovType.OUT else MovType.IN) },
            colors = listOf(Palette.Alert, Palette.Income),
        )

        // Monto grande (mantener pulsado = Pegar) + botón Pegar
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(44.dp))
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .combinedClickable(
                        onClick = {},
                        onLongClick = { paste() },
                        onLongClickLabel = stringResource(R.string.paste),
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    (if (type == MovType.OUT) "− " else "+ ") + "R$ " + AmountInput.display(amount),
                    fontFamily = Grotesk,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (amount.length > 8) 36.sp else 46.sp,
                    color = if (amount.isEmpty()) Palette.Soft else typeColor,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
                val hintText = hint?.let { stringResource(it) } ?: when {
                    category == Category.PAGO_TARJETA -> stringResource(R.string.hint_card_payment)
                    type == MovType.OUT && medio.isCredit -> stringResource(R.string.hint_credit)
                    type == MovType.OUT -> stringResource(R.string.hint_out)
                    else -> stringResource(R.string.hint_in)
                }
                val warnHint = hint == R.string.need_amount || hint == R.string.paste_no_number ||
                    (hint == null && (category == Category.PAGO_TARJETA || (type == MovType.OUT && medio.isCredit)))
                Text(
                    hintText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = when {
                        hint == R.string.need_amount || hint == R.string.paste_no_number -> Palette.Alert
                        warnHint -> Palette.Warn
                        else -> Palette.Soft
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            RoundIconButton(
                Ico.CLIPBOARD,
                stringResource(R.string.paste),
                onClick = { paste() },
                color = Palette.Ink,
                background = Palette.Panel2,
                enabled = canPaste,
                iconSize = 20.dp,
            )
        }

        // Motivo
        Row(
            Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Palette.Panel)
                .border(1.dp, Palette.Line, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.motivo_label), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Palette.Soft)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (motivo.isEmpty()) {
                    Text(
                        stringResource(if (type == MovType.IN) R.string.motivo_hint_in else R.string.motivo_hint_out),
                        fontSize = 15.sp,
                        color = Palette.Soft.copy(alpha = 0.75f),
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = motivo,
                    onValueChange = { motivo = it.take(120); if (hint == R.string.paste_ok) hint = null },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = Inter, fontSize = 15.sp, color = Palette.Ink),
                    cursorBrush = SolidColor(Palette.Accent),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Categoría
        Column {
            Text(
                stringResource(
                    when {
                        manualCategory != null -> R.string.category_label
                        autoCategory != null -> R.string.category_suggested
                        else -> R.string.category_optional
                    },
                ),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Palette.Soft,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Category.forType(type).forEach { c ->
                    val on = category == c
                    val look = lookOf(c)
                    Column(
                        Modifier
                            .width(70.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.RadioButton) { manualCategory = if (on && manualCategory != null) null else c }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(52.dp)
                                .then(if (on) Modifier.border(2.dp, Palette.Accent, RoundedCornerShape(18.dp)) else Modifier)
                                .padding(2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.size(46.dp).background(look.tint(dark), RoundedCornerShape(15.dp)),
                                contentAlignment = Alignment.Center,
                            ) { Glyph(look.path, look.color(dark), size = 22.dp) }
                        }
                        Text(
                            look.short,
                            fontSize = 11.5.sp,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            color = if (on) Palette.Ink else Palette.Soft,
                            maxLines = 1,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }

        // Medio de pago
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Medio.entries
                .filter { type == MovType.OUT || !it.isCredit } // a la tarjeta de crédito no "entra" plata
                .forEach { md -> ChoiceChip(md.label, selected = md == medio, onClick = { medio = md; if (md == Medio.EFECTIVO) pix = false }) }
            // Pix sale o entra por la cuenta elegida; al marcarlo con efectivo, pasa a Nubank débito.
            ChoiceChip(stringResource(R.string.pix), selected = pix, filled = true, onClick = {
                pix = !pix
                if (pix) medio = Pix.medioFor(medio)
            })
        }

        // Teclado
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", ",", "0", "⌫")
        val delLabel = stringResource(R.string.key_delete)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            keys.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { k ->
                        Box(
                            Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Palette.Panel)
                                .combinedClickable(
                                    role = Role.Button,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        amount = if (k == "⌫") AmountInput.backspace(amount) else AmountInput.press(amount, k[0])
                                        if (hint != null) hint = null
                                    },
                                    onLongClick = if (k == "⌫") ({ amount = "" }) else null,
                                )
                                .then(if (k == "⌫") Modifier.semantics { contentDescription = delLabel } else Modifier),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (k == "⌫") Glyph(Ico.BACKSPACE, Palette.Ink, size = 24.dp)
                            else Text(k, fontFamily = Grotesk, fontSize = 22.sp, fontWeight = FontWeight.Medium, color = Palette.Ink)
                        }
                    }
                }
            }
        }

        PrimaryButton(
            stringResource(if (type == MovType.OUT) R.string.save_out else R.string.save_in),
            onClick = { submit() },
            modifier = Modifier.fillMaxWidth().height(54.dp),
        )
        if (onMoreOptions != null) {
            TextButton(onClick = onMoreOptions, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.more_options), color = Palette.Accent, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
