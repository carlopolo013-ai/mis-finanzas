package com.misgastos.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.misgastos.app.R
import com.misgastos.app.core.Finance
import com.misgastos.app.core.Medio
import com.misgastos.app.core.Money
import com.misgastos.app.core.Recurring
import com.misgastos.app.core.Subs
import com.misgastos.app.data.Repo
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

/** Qué abrir en el formulario: una suscripción existente o una nueva (null). */
private class SubRequest(val sub: Recurring?)

/** Planificar → Suscripciones: valor, día de cobro y medio de cada una. */
@Composable
fun SuscripcionesContent(announce: Announce) {
    val context = LocalContext.current
    val rec by Repo.recurring.collectAsState()
    val today = LocalDate.now()
    val subs = remember(rec, today) { Subs.byNextCharge(Subs.of(rec), today) }
    val monthly = Subs.monthly(subs)
    val onCard = subs.filter { it.medio.isCredit }.sumOf { it.cents }
    var editing by remember { mutableStateOf<SubRequest?>(null) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "totals") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SubStat(stringResource(R.string.subs_month), Money.format(monthly), Modifier.weight(1f))
                SubStat(stringResource(R.string.subs_year), Money.format(monthly * 12), Modifier.weight(1f))
            }
            if (onCard > 0) {
                SoftText(stringResource(R.string.subs_on_card, Money.format(onCard)), Modifier.padding(top = 10.dp))
            }
        }
        if (subs.isEmpty()) {
            item(key = "empty") { SoftText(stringResource(R.string.subs_empty), Modifier.padding(4.dp), size = 14.sp) }
        }
        items(subs, key = { it.id }) { s ->
            val days = Finance.daysUntil(s.day, today)
            Panel(Modifier.clickable { editing = SubRequest(s) }, padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TintedIcon(Ico.PLAY, Palette.Accent, Palette.AccentTint, box = 38.dp, icon = 18.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(s.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink, maxLines = 1)
                        Text(
                            stringResource(R.string.subs_meta, s.day, s.medio.label),
                            fontSize = 12.5.sp,
                            color = Palette.Soft,
                            maxLines = 1,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        MoneyText(Money.format(s.cents), size = 16.sp)
                        val soon = days != null && days <= 3
                        Text(
                            when (days) {
                                null -> ""
                                0 -> stringResource(R.string.subs_today)
                                1 -> stringResource(R.string.subs_tomorrow)
                                else -> stringResource(R.string.subs_in_days, days)
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (soon) Palette.Warn else Palette.Soft,
                        )
                    }
                }
            }
        }
        item(key = "add") {
            PrimaryButton(stringResource(R.string.subs_add), { editing = SubRequest(null) }, Modifier.fillMaxWidth())
            SoftText(stringResource(R.string.subs_note), Modifier.padding(top = 10.dp))
        }
    }

    editing?.let { req ->
        SubDialog(
            initial = req.sub,
            today = today,
            onDismiss = { editing = null },
            onSave = { r ->
                editing = null
                val old = req.sub
                Repo.upsertRecurring(context, r)
                if (old == null) {
                    announce(context.getString(R.string.subs_added, r.title)) {
                        Repo.removeRecurring(context, r.id)
                        Repo.movements.value.filter { it.id.startsWith(Recurring.ID_PREFIX + r.id) }
                            .forEach { Repo.remove(context, it.id) }
                    }
                } else {
                    announce(context.getString(R.string.saved)) { Repo.upsertRecurring(context, old) }
                }
            },
            onDelete = { old ->
                editing = null
                Repo.removeRecurring(context, old.id)
                announce(context.getString(R.string.subs_deleted, old.title)) { Repo.upsertRecurring(context, old) }
            },
        )
    }
}

@Composable
private fun SubStat(label: String, value: String, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(18.dp), color = Palette.Panel, border = androidx.compose.foundation.BorderStroke(1.dp, Palette.Line), modifier = modifier) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(label, fontSize = 12.sp, color = Palette.Soft)
            MoneyText(value, size = 18.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun SubDialog(
    initial: Recurring?,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (Recurring) -> Unit,
    onDelete: (Recurring) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.note ?: "") }
    var cents by remember { mutableLongStateOf(initial?.cents ?: 0L) }
    var dayText by remember { mutableStateOf(initial?.day?.toString() ?: "") }
    var medio by remember { mutableStateOf(initial?.medio ?: Medio.NUBANK_CREDITO) }
    var chargeNow by remember { mutableStateOf(true) }
    val day = dayText.toIntOrNull()?.takeIf { it in 1..31 }
    val ok = name.isNotBlank() && cents > 0 && day != null
    val month = YearMonth.from(today)
    val passed = initial == null && day != null && minOf(day, month.lengthOfMonth()) <= today.dayOfMonth

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.subs_add else R.string.subs_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text(stringResource(R.string.subs_name)) },
                    placeholder = { Text(stringResource(R.string.subs_name_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MoneyField(stringResource(R.string.amount), cents, "subc", { cents = it }, Modifier.weight(1.4f))
                    OutlinedTextField(
                        value = dayText,
                        onValueChange = { v -> dayText = v.filter { it.isDigit() }.take(2) },
                        label = { Text(stringResource(R.string.subs_day)) },
                        singleLine = true,
                        isError = dayText.isNotEmpty() && day == null,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Medio.entries.forEach { m -> ChoiceChip(m.label, m == medio, { medio = m }) }
                }
                if (passed) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { chargeNow = !chargeNow }) {
                        Checkbox(checked = chargeNow, onCheckedChange = { chargeNow = it })
                        Text(stringResource(R.string.subs_charge_now, day!!), fontSize = 13.5.sp, color = Palette.Ink)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = ok, onClick = {
                val d = day ?: return@TextButton
                val r = if (initial == null) {
                    Subs.create(UUID.randomUUID().toString(), name, cents, d, medio, today, chargeNow)
                } else {
                    initial.copy(note = name.trim(), cents = cents, day = d, medio = medio, pix = initial.pix && !medio.isCredit)
                }
                onSave(r)
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            Row {
                if (initial != null) {
                    TextButton(onClick = { onDelete(initial) }) { Text(stringResource(R.string.delete), color = Palette.Alert) }
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}
