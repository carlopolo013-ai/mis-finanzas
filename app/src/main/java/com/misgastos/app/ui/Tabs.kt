package com.misgastos.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.misgastos.app.R
import com.misgastos.app.core.Card
import com.misgastos.app.core.Category
import com.misgastos.app.core.Csv
import com.misgastos.app.core.Debt
import com.misgastos.app.core.Fechas
import com.misgastos.app.core.Finance
import com.misgastos.app.core.Medio
import com.misgastos.app.core.MovType
import com.misgastos.app.core.Money
import com.misgastos.app.core.Movement
import com.misgastos.app.core.ThemeMode
import com.misgastos.app.core.Totals
import com.misgastos.app.core.isExpense
import com.misgastos.app.data.Repo
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID


private fun List<Movement>.ofMonth(month: YearMonth) = filter { YearMonth.from(it.date) == month }

// ───────────────────────────── Resumen ─────────────────────────────

@Composable
fun ResumenTab(
    month: YearMonth,
    onMonth: (YearMonth) -> Unit,
    announce: Announce,
    openEditor: (Movement?) -> Unit,
    onGoToData: () -> Unit,
) {
    val context = LocalContext.current
    val all by Repo.movements.collectAsState()
    val config by Repo.config.collectAsState()
    var editBudgets by remember { mutableStateOf(false) }
    val cardPending = remember(all) { Card.pending(all) }
    val usesCredit = remember(all) { Card.usesCredit(all) }
    val needsBackup = remember(all, config.lastBackup) { backupOverdue(all, config.lastBackup) }

    val list = remember(all, month) { all.ofMonth(month) }
    val income = Totals.income(list)
    val expense = Totals.expense(list)
    val balance = income - expense
    val outs = list.filter { it.isExpense }
    val byCat = outs.groupBy { it.category }.mapValues { (_, l) -> l.sumOf { it.cents } }
    val byMedio = outs.groupBy { it.medio }.mapValues { (_, l) -> l.sumOf { it.cents } }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenPadding) {
        if (needsBackup) {
            item(key = "backup") {
                Surface(
                    color = Palette.Panel2,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.backup_reminder), modifier = Modifier.weight(1f))
                        TextButton(onClick = onGoToData) { Text(stringResource(R.string.backup_go)) }
                    }
                }
            }
        }

        item(key = "header") { HeaderBlock(month, onMonth, announce, openEditor) }

        item(key = "hero") {
            Column(Modifier.padding(top = 16.dp)) {
                SoftText(stringResource(R.string.balance_of, Fechas.mes(month.monthValue)))
                Text(
                    Money.format(balance),
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Light,
                    maxLines = 1,
                    color = if (balance < 0) Palette.Alert else Palette.Ink,
                    modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        stringResource(R.string.entered),
                        (if (income > 0) "+ " else "") + Money.format(income),
                        Palette.Income,
                        Modifier.weight(1f),
                    )
                    StatCard(
                        stringResource(R.string.spent),
                        (if (expense > 0) "− " else "") + Money.format(expense),
                        Palette.Ink,
                        Modifier.weight(1f),
                    )
                }
                if (usesCredit) {
                    Panel(Modifier.padding(top = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.card_pending), modifier = Modifier.weight(1f))
                            Text(
                                Money.format(cardPending),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (cardPending > 0) Palette.Alert else Palette.Ink,
                            )
                        }
                        SoftText(stringResource(R.string.card_pending_note), Modifier.padding(top = 4.dp))
                    }
                }
            }
        }

        item(key = "cats") {
            SectionTitle(stringResource(R.string.by_category)) {
                TextButton(onClick = { editBudgets = !editBudgets }) {
                    Text(stringResource(if (editBudgets) R.string.done_budgets else R.string.edit_budgets))
                }
            }
            val cats = Category.forType(MovType.OUT)
                .filter { it.countsAsExpense }
                .filter { editBudgets || (byCat[it] ?: 0L) > 0L || (config.budgets[it.key] ?: 0L) > 0L }
                .sortedByDescending { byCat[it] ?: 0L }
            val max = (cats.maxOfOrNull { maxOf(byCat[it] ?: 0L, config.budgets[it.key] ?: 0L) } ?: 1L).coerceAtLeast(1L)
            Panel {
                if (cats.isEmpty()) {
                    SoftText(stringResource(R.string.no_out))
                }
                cats.forEachIndexed { i, cat ->
                    val spent = byCat[cat] ?: 0L
                    val budget = config.budgets[cat.key] ?: 0L
                    val color = when {
                        budget > 0 && spent > budget -> Palette.Alert
                        budget > 0 && spent * 10 >= budget * 8 -> Palette.Warn
                        else -> Palette.Bar
                    }
                    Column(Modifier.padding(top = if (i == 0) 0.dp else 14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(cat.label, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (editBudgets) {
                                MoneyField(
                                    label = null,
                                    cents = budget,
                                    resetKey = cat.key,
                                    placeholder = stringResource(R.string.budget),
                                    onValue = { v ->
                                        Repo.updateConfig(context) { c ->
                                            c.copy(budgets = if (v > 0) c.budgets + (cat.key to v) else c.budgets - cat.key)
                                        }
                                    },
                                    modifier = Modifier.width(140.dp),
                                )
                            } else {
                                Text(Money.format(spent), fontWeight = FontWeight.Medium)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        ProgressBar(spent.toFloat() / max, color)
                        if (!editBudgets) {
                            when {
                                budget == 0L -> SoftText(stringResource(R.string.no_budget), Modifier.padding(top = 4.dp))
                                spent > budget -> SoftText(
                                    stringResource(R.string.over_budget, Money.format(spent - budget)),
                                    Modifier.padding(top = 4.dp),
                                    color = Palette.Alert,
                                )
                                else -> SoftText(
                                    stringResource(R.string.left_budget, Money.format(budget - spent), Money.format(budget)),
                                    Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "medios") {
            SectionTitle(stringResource(R.string.by_medio))
            Panel {
                val maxM = (byMedio.values.maxOrNull() ?: 1L).coerceAtLeast(1L)
                val shown = Medio.entries.filter { (byMedio[it] ?: 0L) > 0L }
                if (shown.isEmpty()) SoftText(stringResource(R.string.no_out))
                shown.forEachIndexed { i, medio ->
                    val v = byMedio[medio] ?: 0L
                    Column(Modifier.padding(top = if (i == 0) 0.dp else 14.dp)) {
                        Row {
                            Text(medio.label, modifier = Modifier.weight(1f))
                            Text(Money.format(v), fontWeight = FontWeight.Medium)
                        }
                        Spacer(Modifier.height(6.dp))
                        ProgressBar(v.toFloat() / maxM, Palette.Bar)
                    }
                }
            }
        }
    }
}

// ─────────────────────────── Movimientos ───────────────────────────

@Composable
fun MovimientosTab(
    month: YearMonth,
    onMonth: (YearMonth) -> Unit,
    announce: Announce,
    openEditor: (Movement?) -> Unit,
) {
    val context = LocalContext.current
    val all by Repo.movements.collectAsState()
    val recurring by Repo.recurring.collectAsState()
    val monthList = remember(all, month) {
        all.ofMonth(month).sortedWith(compareByDescending<Movement> { it.date }.thenByDescending { it.ts })
    }
    val byDay = remember(monthList) { monthList.groupBy { it.date } }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenPadding) {
        item(key = "header") { HeaderBlock(month, onMonth, announce, openEditor) }
        if (monthList.isEmpty()) {
            item(key = "empty") {
                SoftText(stringResource(R.string.no_movs), Modifier.padding(vertical = 24.dp))
            }
        } else {
            byDay.forEach { (day, dayMovs) ->
                item(key = "day-$day") {
                    SoftText(Fechas.diaLargo(day), Modifier.padding(top = 20.dp, bottom = 4.dp))
                }
                items(dayMovs, key = { it.id }) { m ->
                    MovementRow(m, onClick = { openEditor(m) })
                }
            }
        }

        item(key = "rec-title") {
            SectionTitle(stringResource(R.string.recurring_title))
            SoftText(stringResource(R.string.recurring_note), Modifier.padding(bottom = 8.dp))
        }
        items(recurring.sortedBy { it.day }, key = { "rec-" + it.id }) { r ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(r.title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    SoftText(stringResource(R.string.recurring_meta, r.day, r.category.label, r.medio.label))
                }
                Text(
                    r.signedAmount,
                    color = if (r.type == MovType.IN) Palette.Income else Palette.Ink,
                    maxLines = 1,
                )
                TextButton(onClick = {
                    Repo.removeRecurring(context, r.id)
                    announce(context.getString(R.string.recurring_removed)) { Repo.upsertRecurring(context, r) }
                }) { Text(stringResource(R.string.remove)) }
            }
        }
    }
}

// ───────────────────────────── Deudas ──────────────────────────────

/** Qué deuda está abierta en el formulario: [debt] = null para una nueva. */
private class DebtRequest(val debt: Debt?)

@Composable
fun DeudasTab(announce: Announce) {
    val context = LocalContext.current
    val debts by Repo.debts.collectAsState()
    var editing by remember { mutableStateOf<DebtRequest?>(null) }
    val today = LocalDate.now()
    val sorted = remember(debts, today) { debts.sortedBy { Finance.daysUntil(it.dueDay, today) ?: 99 } }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenPadding) {
        item(key = "title") {
            Text(
                stringResource(R.string.tab_debts),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Medium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 16.dp)) {
                StatCard(
                    stringResource(R.string.debt_total),
                    Money.format(debts.sumOf { it.balance }),
                    Palette.Ink,
                    Modifier.weight(1f),
                )
                StatCard(
                    stringResource(R.string.debt_monthly),
                    Money.format(debts.sumOf { it.installment }),
                    Palette.Ink,
                    Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        if (sorted.isEmpty()) {
            item(key = "empty") { SoftText(stringResource(R.string.no_debts), Modifier.padding(bottom = 12.dp)) }
        }

        items(sorted, key = { it.id }) { d ->
            DebtCard(
                debt = d,
                today = today,
                onEdit = { editing = DebtRequest(d) },
                onPay = {
                    val old = d
                    val updated = d.copy(balance = (d.balance - d.installment).coerceAtLeast(0L))
                    val payment = Movement(
                        id = UUID.randomUUID().toString(),
                        type = MovType.OUT,
                        cents = d.installment,
                        category = Category.DEUDAS,
                        date = today,
                        note = d.creditor,
                        ts = System.currentTimeMillis(),
                        medio = Repo.config.value.medio,
                    )
                    Repo.upsertDebt(context, updated)
                    Repo.upsert(context, payment)
                    announce(context.getString(R.string.debt_paid)) {
                        Repo.upsertDebt(context, old)
                        Repo.remove(context, payment.id)
                    }
                },
            )
        }

        item(key = "add") {
            Button(onClick = { editing = DebtRequest(null) }, modifier = Modifier.padding(top = 4.dp)) {
                Text(stringResource(R.string.add_debt))
            }
        }
    }

    editing?.let { req ->
        DebtDialog(
            initial = req.debt,
            onDismiss = { editing = null },
            onSave = { d ->
                val old = req.debt
                editing = null
                Repo.upsertDebt(context, d)
                announce(context.getString(R.string.saved)) {
                    if (old == null) Repo.removeDebt(context, d.id) else Repo.upsertDebt(context, old)
                }
            },
            onDelete = { old ->
                editing = null
                Repo.removeDebt(context, old.id)
                announce(context.getString(R.string.deleted)) { Repo.upsertDebt(context, old) }
            },
        )
    }
}

@Composable
private fun DebtCard(debt: Debt, today: LocalDate, onEdit: () -> Unit, onPay: () -> Unit) {
    val days = Finance.daysUntil(debt.dueDay, today)
    val parts = buildList {
        if (debt.installment > 0) add(stringResource(R.string.installment_of, Money.format(debt.installment)))
        if (days != null) {
            val due = when (days) {
                0 -> stringResource(R.string.due_today)
                1 -> stringResource(R.string.due_tomorrow)
                else -> stringResource(R.string.due_in, days)
            }
            add("$due (${stringResource(R.string.due_day, debt.dueDay)})")
        }
        if (debt.note.isNotBlank()) add(debt.note)
    }
    Panel(Modifier.padding(bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                debt.creditor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(Money.format(debt.balance))
        }
        if (parts.isNotEmpty()) {
            SoftText(
                parts.joinToString(" · "),
                Modifier.padding(top = 4.dp),
                color = if (days != null && days <= 5) Palette.Alert else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            if (debt.installment > 0 && debt.balance > 0) {
                OutlinedButton(onClick = onPay) { Text(stringResource(R.string.pay_installment)) }
                Spacer(Modifier.width(8.dp))
            }
            TextButton(onClick = onEdit) { Text(stringResource(R.string.edit)) }
        }
    }
}

// ─────────────────────────── Proyección ────────────────────────────

@Composable
fun ProyeccionTab() {
    val context = LocalContext.current
    val config by Repo.config.collectAsState()
    val all by Repo.movements.collectAsState()
    val p = config.proj
    val now = YearMonth.now()
    val rows = remember(p, now) { Finance.project(p, now) }
    val total = rows.sumOf { it.result }
    val maxAbs = (rows.maxOfOrNull { kotlin.math.abs(it.result) } ?: 1L).coerceAtLeast(1L)
    val real = remember(all, now) { Finance.realMonthlyAverage(all, now) }
    var resetKey by remember { mutableIntStateOf(0) }

    fun setProj(change: (com.misgastos.app.core.ProjParams) -> com.misgastos.app.core.ProjParams) {
        Repo.updateConfig(context) { it.copy(proj = change(it.proj)) }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenPadding) {
        item(key = "head") {
            Text(
                if (total < 0) stringResource(R.string.proj_head_neg, Money.format(-total))
                else stringResource(R.string.proj_head_pos, Money.format(total)),
                fontSize = 28.sp,
                fontWeight = FontWeight.Light,
                modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
            )
            val first = rows.first()
            val after = rows.firstOrNull { it.result != first.result }
            if (after != null && first.result < 0 && after.result < 0) {
                SoftText(
                    stringResource(
                        R.string.proj_sub,
                        Money.format(-first.result),
                        Money.format(-after.result),
                        Fechas.mes(after.month.monthValue),
                    ),
                    Modifier.padding(bottom = 8.dp),
                )
            }
        }

        item(key = "rows") {
            Panel {
                rows.forEach { r ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                        SoftText(Fechas.mesCorto(r.month), Modifier.width(56.dp))
                        Box(Modifier.weight(1f)) {
                            ProgressBar(
                                kotlin.math.abs(r.result).toFloat() / maxAbs,
                                if (r.result >= 0) Palette.Income else Palette.Alert,
                                height = 14.dp,
                            )
                        }
                        Text(
                            (if (r.result < 0) "− " else "+ ") + Money.format(kotlin.math.abs(r.result)),
                            fontSize = 14.sp,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            modifier = Modifier.width(112.dp),
                        )
                    }
                    SoftText(
                        stringResource(R.string.proj_acc, Money.format(r.accumulated)),
                        Modifier.padding(start = 56.dp),
                    )
                }
            }
        }

        item(key = "params") {
            SectionTitle(stringResource(R.string.proj_params))
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MoneyField(stringResource(R.string.proj_income), p.income, "inc$resetKey", { v -> setProj { it.copy(income = v) } }, Modifier.fillMaxWidth())
                    MoneyField(stringResource(R.string.proj_benefit), p.benefit, "seg$resetKey", { v -> setProj { it.copy(benefit = v) } }, Modifier.fillMaxWidth())
                    MonthField(
                        label = stringResource(R.string.proj_until),
                        value = p.benefitUntil,
                        resetKey = "until$resetKey",
                        onValue = { ym -> setProj { it.copy(benefitUntil = ym) } },
                    )
                    MoneyField(stringResource(R.string.proj_spend), p.spend, "spend$resetKey", { v -> setProj { it.copy(spend = v) } }, Modifier.fillMaxWidth())
                    MoneyField(stringResource(R.string.proj_start), p.start, "start$resetKey", { v -> setProj { it.copy(start = v) } }, Modifier.fillMaxWidth())
                }
                SoftText(stringResource(R.string.proj_note), Modifier.padding(top = 10.dp))
                if (real != null) {
                    val (avg, n) = real
                    val monthsText = if (n == 1) stringResource(R.string.full_month_one) else stringResource(R.string.full_months, n)
                    Surface(
                        color = Palette.Panel2,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(stringResource(R.string.proj_real, Money.format(avg), monthsText))
                            OutlinedButton(
                                onClick = { setProj { it.copy(spend = avg) }; resetKey++ },
                                modifier = Modifier.padding(top = 8.dp),
                            ) { Text(stringResource(R.string.use_real)) }
                        }
                    }
                }
            }
        }
    }
}

/** Campo de mes "AAAA-MM" (o "MM/AAAA"). Vacío = sin fecha de fin. */
@Composable
private fun MonthField(label: String, value: YearMonth?, resetKey: Any, onValue: (YearMonth?) -> Unit) {
    var text by remember(resetKey) { mutableStateOf(value?.let(Fechas::monthInput) ?: "") }
    OutlinedTextField(
        value = text,
        onValueChange = { v ->
            text = v
            if (v.isBlank()) onValue(null) else Fechas.parseMonth(v)?.let(onValue)
        },
        label = { Text(label) },
        placeholder = { Text("2027-03") },
        singleLine = true,
        isError = text.isNotBlank() && Fechas.parseMonth(text) == null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}

// ────────────────────────────── Datos ──────────────────────────────

@Composable
fun DatosTab(announce: Announce) {
    val context = LocalContext.current
    val all by Repo.movements.collectAsState()
    val config by Repo.config.collectAsState()
    var pendingRestore by remember { mutableStateOf<Repo.Snapshot?>(null) }

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(Repo.exportJson().toByteArray(Charsets.UTF_8)) }
                    ?: error("sin salida")
            }.isSuccess
            if (ok) Repo.updateConfig(context) { it.copy(lastBackup = System.currentTimeMillis()) }
            announce(context.getString(if (ok) R.string.backup_saved else R.string.fail), null)
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            }.getOrNull()
            val snap = text?.let { Repo.parseBackup(it) }
            if (snap == null) announce(context.getString(R.string.backup_invalid), null) else pendingRestore = snap
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(Csv.build(Repo.movements.value).toByteArray(Charsets.UTF_8)) }
                    ?: error("sin salida")
            }.isSuccess
            announce(context.getString(if (ok) R.string.csv_saved else R.string.fail), null)
        }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenPadding) {
        item(key = "store") {
            Text(
                stringResource(R.string.tab_data),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Medium,
            )
            SectionTitle(stringResource(R.string.appearance_title))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeMode.entries.forEach { mode ->
                    ChoiceChip(mode.label, selected = config.theme == mode) {
                        Repo.updateConfig(context) { it.copy(theme = mode) }
                    }
                }
            }
            SoftText(stringResource(R.string.appearance_note), Modifier.padding(top = 6.dp))
            SectionTitle(stringResource(R.string.store_title))
            SoftText(stringResource(R.string.store_text))
        }
        item(key = "backup") {
            SectionTitle(stringResource(R.string.backup_title))
            val last = config.lastBackup
            SoftText(
                if (last == 0L) stringResource(R.string.backup_never)
                else stringResource(R.string.backup_last, Fechas.corta(java.time.Instant.ofEpochMilli(last).atZone(java.time.ZoneId.systemDefault()).toLocalDate())),
                Modifier.padding(bottom = 8.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { backupLauncher.launch("mis-finanzas-copia-${LocalDate.now()}.json") }) {
                    Text(stringResource(R.string.backup_save))
                }
                OutlinedButton(onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) {
                    Text(stringResource(R.string.backup_restore))
                }
            }
            SoftText(stringResource(R.string.backup_note), Modifier.padding(top = 8.dp))
        }

        item(key = "export") {
            SectionTitle(stringResource(R.string.export_title))
            SoftText(stringResource(R.string.movs_count, all.size), Modifier.padding(bottom = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { saveLauncher.launch("mis-finanzas-${LocalDate.now()}.csv") },
                    enabled = all.isNotEmpty(),
                ) { Text(stringResource(R.string.save_csv)) }
                OutlinedButton(
                    onClick = {
                        val ok = runCatching {
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm.setPrimaryClip(ClipData.newPlainText("CSV", Csv.build(all)))
                        }.isSuccess
                        announce(context.getString(if (ok) R.string.csv_copied else R.string.fail), null)
                    },
                    enabled = all.isNotEmpty(),
                ) { Text(stringResource(R.string.copy_csv)) }
            }
            SoftText(stringResource(R.string.csv_note), Modifier.padding(top = 8.dp))
        }
    }
    pendingRestore?.let { snap ->
        val current = Repo.snapshot()
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text(stringResource(R.string.restore_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.restore_text,
                        current.movs.size, current.debts.size,
                        snap.movs.size, snap.debts.size, snap.recurring.size,
                    ),
                )
            },
            confirmButton = {
                Button(onClick = {
                    pendingRestore = null
                    val previous = Repo.snapshot()
                    Repo.restore(context, snap)
                    announce(context.getString(R.string.backup_restored)) { Repo.restore(context, previous) }
                }) { Text(stringResource(R.string.backup_restore)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

/** Hay que recordar la copia: nunca se hizo y hay datos de hace más de 7 días, o la última tiene más de 30 días. */
private fun backupOverdue(movs: List<Movement>, lastBackup: Long): Boolean {
    if (movs.isEmpty()) return false
    val day = 24L * 60 * 60 * 1000
    val now = System.currentTimeMillis()
    return if (lastBackup == 0L) {
        val oldest = movs.minOf { it.ts }
        oldest in 1 until now - 7 * day
    } else {
        now - lastBackup > 30 * day
    }
}
