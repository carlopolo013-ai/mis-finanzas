package com.misgastos.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.misgastos.app.core.Pix
import com.misgastos.app.core.ProjParams
import com.misgastos.app.core.ThemeMode
import com.misgastos.app.core.Totals
import com.misgastos.app.core.isExpense
import com.misgastos.app.data.DriveSync
import com.misgastos.app.data.Repo
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlin.math.abs

private fun List<Movement>.ofMonth(month: YearMonth) = filter { YearMonth.from(it.date) == month }

private fun monthTitle(m: YearMonth) = "${Fechas.mesCapitalizado(m.monthValue)} ${m.year}"

// ───────────────────────────── Inicio ─────────────────────────────

@Composable
fun InicioTab(
    month: YearMonth,
    onMonth: (YearMonth) -> Unit,
    openEditor: (Movement?) -> Unit,
    onSeeAll: () -> Unit,
    onGoToSettings: () -> Unit,
) {
    val context = LocalContext.current
    val all by Repo.movements.collectAsState()
    val config by Repo.config.collectAsState()
    val dark = LocalAppColors.current.dark
    var editBudgets by remember { mutableStateOf(false) }
    val cardPending = remember(all) { Card.pending(all) }
    val usesCredit = remember(all) { Card.usesCredit(all) }
    val needsBackup = remember(all, config.lastBackup) { backupOverdue(all, config.lastBackup) }
    val drive by DriveSync.status.collectAsState()

    val list = remember(all, month) {
        all.ofMonth(month).sortedWith(compareByDescending<Movement> { it.date }.thenByDescending { it.ts })
    }
    val income = Totals.income(list)
    val expense = Totals.expense(list)
    val balance = income - expense
    val prevExpense = remember(all, month) { Totals.expense(all.ofMonth(month.minusMonths(1))) }
    val outs = list.filter { it.isExpense }
    val byCat = outs.groupBy { it.category }.mapValues { (_, l) -> l.sumOf { it.cents } }
    val byMedio = outs.groupBy { it.medio }.mapValues { (_, l) -> l.sumOf { it.cents } }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(0.dp)) {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                RoundIconButton(Ico.CHEV_L, stringResource(R.string.prev_month), { onMonth(month.minusMonths(1)) })
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.app_name).uppercase(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = Palette.Soft,
                    )
                    Text(monthTitle(month), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
                }
                RoundIconButton(Ico.CHEV_R, stringResource(R.string.next_month), { onMonth(month.plusMonths(1)) })
                Spacer(Modifier.width(4.dp))
                RoundIconButton(
                    if (dark) Ico.SUN else Ico.MOON,
                    stringResource(if (dark) R.string.to_light else R.string.to_dark),
                    onClick = { Repo.updateConfig(context) { it.copy(theme = if (dark) ThemeMode.LIGHT else ThemeMode.DARK) } },
                    color = Palette.Ink,
                    background = Palette.Panel,
                    border = Palette.Line,
                    iconSize = 20.dp,
                )
            }
        }

        if (needsBackup && !drive.enabled) {
            item(key = "backup") {
                Panel(Modifier.padding(top = 14.dp), padding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TintedIcon(Ico.SHIELD_OK, Palette.Accent, Palette.AccentTint, box = 36.dp, icon = 18.dp)
                        Text(
                            stringResource(R.string.backup_reminder),
                            fontSize = 13.5.sp,
                            color = Palette.Ink,
                            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                        )
                        TextButton(onClick = onGoToSettings) {
                            Text(stringResource(R.string.backup_go), color = Palette.Accent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item(key = "hero") {
            HeroCard(month, balance, income, expense, prevExpense, Modifier.padding(top = 16.dp))
        }

        if (usesCredit) {
            item(key = "card") {
                Panel(Modifier.padding(top = 14.dp), padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TintedIcon(Ico.CARD, Palette.Warn, Palette.WarnTint)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(stringResource(R.string.card_pending), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
                            Text(
                                stringResource(if (cardPending > 0) R.string.card_pending_short else R.string.card_clear),
                                fontSize = 12.5.sp,
                                color = Palette.Soft,
                            )
                        }
                        MoneyText(Money.format(cardPending), color = if (cardPending > 0) Palette.Warn else Palette.Soft, size = 16.sp)
                    }
                }
            }
        }

        item(key = "cats") {
            val cats = Category.forType(MovType.OUT)
                .filter { it.countsAsExpense }
                .filter { editBudgets || (byCat[it] ?: 0L) > 0L || (config.budgets[it.key] ?: 0L) > 0L }
                .sortedByDescending { c ->
                    val b = config.budgets[c.key] ?: 0L
                    if (b > 0) (byCat[c] ?: 0L).toDouble() / b + 10 else (byCat[c] ?: 0L).toDouble() / 1e9
                }
            val over = cats.count { c -> (config.budgets[c.key] ?: 0L).let { b -> b > 0 && (byCat[c] ?: 0L) > b } }
            SectionTitle(stringResource(R.string.by_category)) {
                if (!editBudgets && over > 0) {
                    Text(
                        if (over == 1) stringResource(R.string.over_one) else stringResource(R.string.over_many, over),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Palette.Alert,
                    )
                }
                TextButton(onClick = { editBudgets = !editBudgets }) {
                    Text(
                        stringResource(if (editBudgets) R.string.done_budgets else R.string.edit_budgets),
                        color = Palette.Accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            val maxNoBudget = (cats.maxOfOrNull { byCat[it] ?: 0L } ?: 1L).coerceAtLeast(1L)
            Panel(padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                if (cats.isEmpty()) {
                    SoftText(stringResource(R.string.no_out), Modifier.padding(vertical = 12.dp))
                }
                cats.forEachIndexed { i, cat ->
                    val spent = byCat[cat] ?: 0L
                    val budget = config.budgets[cat.key] ?: 0L
                    val isOver = budget > 0 && spent > budget
                    val near = budget > 0 && !isOver && spent * 10 >= budget * 8
                    val color = when {
                        isOver -> Palette.Alert
                        near -> Palette.Warn
                        budget > 0 -> Palette.Accent
                        else -> Palette.Bar
                    }
                    Column(Modifier.padding(vertical = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CategoryIcon(cat, box = 32.dp, icon = 17.dp)
                            Text(
                                cat.label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Palette.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                            )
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
                            } else if (budget > 0) {
                                Text(
                                    stringResource(R.string.x_of_y, Money.format(spent), Money.format(budget)),
                                    fontSize = 12.5.sp,
                                    color = Palette.Soft,
                                )
                            } else {
                                MoneyText(Money.format(spent), size = 14.sp)
                            }
                        }
                        if (!editBudgets) {
                            Spacer(Modifier.height(10.dp))
                            ProgressBar(if (budget > 0) spent.toFloat() / budget else spent.toFloat() / maxNoBudget, color)
                            val note = when {
                                budget == 0L -> stringResource(R.string.no_budget)
                                isOver -> stringResource(R.string.over_budget, Money.format(spent - budget))
                                near -> stringResource(R.string.near_budget, Money.format(budget - spent))
                                else -> stringResource(R.string.left_budget, Money.format(budget - spent))
                            }
                            Text(
                                note,
                                fontSize = 12.sp,
                                color = when {
                                    isOver -> Palette.Alert
                                    near -> Palette.Warn
                                    else -> Palette.Soft
                                },
                                fontWeight = if (isOver || near) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                    if (i < cats.lastIndex) HorizontalDivider(color = Palette.Line)
                }
            }
        }

        item(key = "recent") {
            SectionTitle(stringResource(R.string.recent)) {
                TextButton(onClick = onSeeAll) {
                    Text(stringResource(R.string.see_all), color = Palette.Accent, fontWeight = FontWeight.SemiBold)
                }
            }
            if (list.isEmpty()) {
                EmptyMonth(Fechas.mes(month.monthValue))
            } else {
                val recent = list.take(5)
                Panel(padding = PaddingValues(horizontal = 16.dp, vertical = 2.dp)) {
                    recent.forEachIndexed { i, m ->
                        MovementItem(m, showDate = true, last = i == recent.lastIndex, onClick = { openEditor(m) })
                    }
                }
            }
        }

        val shownMedios = Medio.entries.filter { (byMedio[it] ?: 0L) > 0L }
        if (shownMedios.isNotEmpty()) {
            item(key = "medios") {
                SectionTitle(stringResource(R.string.by_medio))
                Panel {
                    val maxM = (byMedio.values.maxOrNull() ?: 1L).coerceAtLeast(1L)
                    shownMedios.forEachIndexed { i, medio ->
                        val v = byMedio[medio] ?: 0L
                        Column(Modifier.padding(top = if (i == 0) 0.dp else 14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(medio.label, fontSize = 14.sp, color = Palette.Ink, modifier = Modifier.weight(1f))
                                MoneyText(Money.format(v), size = 14.sp)
                            }
                            Spacer(Modifier.height(8.dp))
                            ProgressBar(v.toFloat() / maxM, Palette.Bar)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(month: YearMonth, balance: Long, income: Long, expense: Long, prevExpense: Long, modifier: Modifier) {
    val pct = if (income > 0) (expense * 100 / income).toInt() else 0
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Hero.Bg),
    ) {
        // Ondas decorativas
        Canvas(Modifier.matchParentSize()) {
            val c = Offset(size.width - 40.dp.toPx(), 40.dp.toPx())
            listOf(60f to 0.35f, 95f to 0.22f, 130f to 0.12f).forEach { (r, a) ->
                drawCircle(Hero.Ring.copy(alpha = a * 0.6f), radius = r.dp.toPx(), center = c, style = Stroke(1.dp.toPx()))
            }
        }
        Column(Modifier.padding(22.dp)) {
            Text(
                stringResource(R.string.left_this_month, Fechas.mes(month.monthValue)),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Hero.Soft,
            )
            MoneyText(
                Money.format(balance),
                color = if (balance < 0) Hero.Out else Hero.Ink,
                size = 40.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
            Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroPill(Ico.ARROW_UP, Hero.In, stringResource(R.string.entered), Money.format(income), Modifier.weight(1f))
                HeroPill(Ico.ARROW_DOWN, Hero.Out, stringResource(R.string.spent), Money.format(expense), Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
            ProgressBar(
                pct / 100f,
                when {
                    pct > 100 -> Hero.Out
                    pct >= 85 -> Color(0xFFF2C46D)
                    else -> Hero.Ring
                },
                height = 8.dp,
                track = Hero.Track,
            )
            Row(Modifier.padding(top = 8.dp)) {
                Text(
                    if (income > 0) stringResource(R.string.spent_pct, pct) else stringResource(R.string.no_income_yet),
                    fontSize = 12.sp,
                    color = Hero.Soft,
                    modifier = Modifier.weight(1f),
                )
                if (prevExpense > 0 && expense > 0) {
                    val d = ((expense - prevExpense) * 100 / prevExpense).toInt()
                    val prevName = Fechas.mes(month.minusMonths(1).monthValue)
                    Text(
                        when {
                            d == 0 -> stringResource(R.string.same_as, prevName)
                            d > 0 -> stringResource(R.string.more_than, d, prevName)
                            else -> stringResource(R.string.less_than, -d, prevName)
                        },
                        fontSize = 12.sp,
                        color = Hero.Soft,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroPill(icon: String, color: Color, label: String, value: String, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Hero.Pill)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Glyph(icon, color, size = 14.dp, stroke = 2.4f)
            Text(label, fontSize = 12.sp, color = Hero.Soft, modifier = Modifier.padding(start = 6.dp))
        }
        MoneyText(value, color = color, size = 18.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun EmptyMonth(monthName: String) {
    Surface(
        shape = CardShape,
        color = Palette.Panel,
        border = BorderStroke(1.dp, Palette.Line),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            TintedIcon(Ico.BOX, Palette.Accent, Palette.AccentTint, box = 56.dp, icon = 26.dp)
            Text(
                stringResource(R.string.empty_title, monthName),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Palette.Ink,
                modifier = Modifier.padding(top = 14.dp),
            )
            SoftText(stringResource(R.string.empty_text), Modifier.padding(top = 6.dp), size = 13.5.sp)
        }
    }
}

// ─────────────────────────── Movimientos ───────────────────────────

@Composable
fun MovimientosTab(month: YearMonth, onMonth: (YearMonth) -> Unit, openEditor: (Movement?) -> Unit) {
    val all by Repo.movements.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) } // 0 todos, 1 salidas, 2 entradas
    val monthList = remember(all, month) {
        all.ofMonth(month).sortedWith(compareByDescending<Movement> { it.date }.thenByDescending { it.ts })
    }
    val q = query.trim().lowercase()
    val shown = remember(monthList, q, filter) {
        monthList.filter { m ->
            (filter == 0 || (filter == 1 && m.type == MovType.OUT) || (filter == 2 && m.type == MovType.IN)) &&
                (q.isEmpty() || "${m.note} ${m.category.label} ${m.medioLabel}".lowercase().contains(q))
        }
    }
    val byDay = remember(shown) { shown.groupBy { it.date } }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenPadding) {
        item(key = "head") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                ScreenTitle(stringResource(R.string.tab_movs), Modifier.weight(1f))
                MonthSwitcher(month, onMonth, Fechas.mesCorto(month))
            }
            // Buscador
            Row(
                Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Palette.Panel)
                    .border(1.dp, Palette.Line, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Glyph(Ico.SEARCH, Palette.Soft, size = 18.dp, stroke = 2f)
                Box(Modifier.weight(1f).padding(start = 10.dp)) {
                    if (query.isEmpty()) Text(stringResource(R.string.search_hint), fontSize = 15.sp, color = Palette.Soft, maxLines = 1)
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it.take(60) },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = Inter, fontSize = 15.sp, color = Palette.Ink),
                        cursorBrush = SolidColor(Palette.Accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(R.string.filter_all, R.string.filter_out, R.string.filter_in).forEachIndexed { i, label ->
                    ChoiceChip(stringResource(label), selected = filter == i, onClick = { filter = i }, filled = true)
                }
            }
            Row(Modifier.padding(top = 12.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniStat(stringResource(R.string.entered), Money.format(Totals.income(monthList)), Palette.Income, Modifier.weight(1f))
                MiniStat(stringResource(R.string.spent), Money.format(Totals.expense(monthList)), Palette.Ink, Modifier.weight(1f))
            }
        }
        if (shown.isEmpty()) {
            item(key = "empty") {
                SoftText(
                    stringResource(if (monthList.isEmpty()) R.string.no_movs else R.string.no_match),
                    Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    size = 14.sp,
                )
            }
        }
        byDay.forEach { (day, dayMovs) ->
            item(key = "day-$day") {
                val net = dayMovs.sumOf { m -> if (m.type == MovType.IN) m.cents else if (m.isExpense) -m.cents else 0L }
                Column(Modifier.padding(top = 14.dp)) {
                    Row(Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                        Text(dayLabel(day), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Palette.Soft, modifier = Modifier.weight(1f))
                        Text(
                            (if (net > 0) "+ " else if (net < 0) "− " else "") + Money.format(abs(net)),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Palette.Soft,
                        )
                    }
                    Panel(padding = PaddingValues(horizontal = 16.dp, vertical = 2.dp)) {
                        dayMovs.forEachIndexed { i, m ->
                            MovementItem(m, showDate = false, last = i == dayMovs.lastIndex, onClick = { openEditor(m) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun dayLabel(d: LocalDate): String {
    val today = LocalDate.now()
    return when (d) {
        today -> stringResource(R.string.today)
        today.minusDays(1) -> stringResource(R.string.yesterday)
        else -> Fechas.diaLargo(d).replaceFirstChar { it.uppercase() }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(18.dp), color = Palette.Panel, border = BorderStroke(1.dp, Palette.Line), modifier = modifier) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(label, fontSize = 12.sp, color = Palette.Soft)
            MoneyText(value, color = color, size = 18.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

// ──────────────────────────── Planificar ───────────────────────────

/** Qué deuda está abierta en el formulario: [debt] = null para una nueva. */
private class DebtRequest(val debt: Debt?)

@Composable
fun PlanificarTab(announce: Announce) {
    var seg by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
            ScreenTitle(stringResource(R.string.tab_plan))
            Segmented(
                listOf(stringResource(R.string.tab_debts), stringResource(R.string.tab_proj)),
                seg,
                { seg = it },
                Modifier.padding(top = 14.dp),
            )
        }
        Box(Modifier.weight(1f)) {
            if (seg == 0) DeudasContent(announce) else ProyeccionContent()
        }
    }
}

@Composable
private fun DeudasContent(announce: Announce) {
    val context = LocalContext.current
    val debts by Repo.debts.collectAsState()
    var editing by remember { mutableStateOf<DebtRequest?>(null) }
    val today = LocalDate.now()
    val sorted = remember(debts, today) { debts.sortedBy { Finance.daysUntil(it.dueDay, today) ?: 99 } }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "totals") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniStat(stringResource(R.string.debt_total), Money.format(debts.sumOf { it.balance }), Palette.Ink, Modifier.weight(1f))
                MiniStat(stringResource(R.string.debt_monthly), Money.format(debts.sumOf { it.installment }), Palette.Ink, Modifier.weight(1f))
            }
        }
        if (sorted.isEmpty()) {
            item(key = "empty") { SoftText(stringResource(R.string.no_debts), Modifier.padding(4.dp), size = 14.sp) }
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
            SecondaryButton(stringResource(R.string.add_debt), onClick = { editing = DebtRequest(null) }, modifier = Modifier.fillMaxWidth())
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
    val soon = days != null && days <= 7
    val left = if (debt.installment > 0) ((debt.balance + debt.installment - 1) / debt.installment).toInt() else 0
    Panel(Modifier.clickable(onClick = onEdit), padding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryIcon(Category.DEUDAS)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(debt.creditor, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Palette.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when {
                        debt.balance <= 0 -> stringResource(R.string.debt_done)
                        left == 1 -> stringResource(R.string.debt_left_one)
                        left > 1 -> stringResource(R.string.debt_left, left)
                        else -> debt.note
                    },
                    fontSize = 12.5.sp,
                    color = Palette.Soft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (days != null) {
                Text(
                    when (days) {
                        0 -> stringResource(R.string.due_today)
                        1 -> stringResource(R.string.due_tomorrow)
                        else -> if (soon) stringResource(R.string.due_in, days) else stringResource(R.string.due_on, debt.dueDay)
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (soon) Palette.Warn else Palette.Soft,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (soon) Palette.WarnTint else Palette.Panel2)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
        Row(Modifier.padding(top = 14.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.balance_label), fontSize = 12.sp, color = Palette.Soft)
                MoneyText(Money.format(debt.balance), size = 20.sp)
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.debt_monthly_one), fontSize = 12.sp, color = Palette.Soft)
                MoneyText(Money.format(debt.installment), size = 20.sp)
            }
        }
        if (debt.installment > 0 && debt.balance > 0) {
            SecondaryButton(stringResource(R.string.pay_installment), onClick = onPay, modifier = Modifier.fillMaxWidth().padding(top = 14.dp))
        }
    }
}

@Composable
private fun ProyeccionContent() {
    val context = LocalContext.current
    val config by Repo.config.collectAsState()
    val all by Repo.movements.collectAsState()
    val p = config.proj
    val now = YearMonth.now()
    val rows = remember(p, now) { Finance.project(p, now) }
    val total = rows.sumOf { it.result }
    val real = remember(all, now) { Finance.realMonthlyAverage(all, now) }
    var resetKey by remember { mutableIntStateOf(0) }
    val firstRed = rows.firstOrNull { it.accumulated < 0 }?.month
    val benefitEnd = p.benefitUntil?.plusMonths(1)

    fun setProj(change: (ProjParams) -> ProjParams) {
        Repo.updateConfig(context) { it.copy(proj = change(it.proj)) }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenPadding) {
        item(key = "head") {
            Text(
                if (total < 0) stringResource(R.string.proj_head_neg, Money.format(-total))
                else stringResource(R.string.proj_head_pos, Money.format(total)),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (total < 0) Palette.Alert else Palette.Ink,
                modifier = Modifier.padding(bottom = 6.dp),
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
                    Modifier.padding(bottom = 12.dp),
                )
            }
        }
        item(key = "rows") {
            Panel(padding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)) {
                rows.forEachIndexed { i, r ->
                    val flag = when (r.month) {
                        firstRed -> stringResource(R.string.proj_red_here)
                        benefitEnd -> stringResource(R.string.proj_benefit_ends)
                        else -> null
                    }
                    Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(Fechas.mesCorto(r.month), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink, modifier = Modifier.width(58.dp))
                        Text(
                            stringResource(if (r.result >= 0) R.string.proj_save else R.string.proj_lose, Money.format(abs(r.result))),
                            fontSize = 12.5.sp,
                            color = Palette.Soft,
                            modifier = Modifier.weight(1f),
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            val col = when {
                                r.accumulated < 0 -> Palette.Alert
                                flag != null -> Palette.Warn
                                else -> Palette.Ink
                            }
                            MoneyText(Money.format(r.accumulated), color = col, size = 15.sp)
                            if (flag != null) Text(flag, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = col)
                        }
                    }
                    if (i < rows.lastIndex) HorizontalDivider(color = Palette.Line)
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
                    Surface(color = Palette.AccentTint, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(stringResource(R.string.proj_real, Money.format(avg), monthsText), color = Palette.Ink, fontSize = 14.sp)
                            TextButton(onClick = { setProj { it.copy(spend = avg) }; resetKey++ }, contentPadding = PaddingValues(0.dp)) {
                                Text(stringResource(R.string.use_real), color = Palette.Accent, fontWeight = FontWeight.SemiBold)
                            }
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
        shape = RoundedCornerShape(14.dp),
        isError = text.isNotBlank() && Fechas.parseMonth(text) == null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}

// ────────────────────────────── Ajustes ──────────────────────────────

@Composable
fun AjustesTab(announce: Announce) {
    val context = LocalContext.current
    val all by Repo.movements.collectAsState()
    val config by Repo.config.collectAsState()
    val recurring by Repo.recurring.collectAsState()
    val drive by DriveSync.status.collectAsState()
    var pendingRestore by remember { mutableStateOf<Repo.Snapshot?>(null) }
    var medioMenu by remember { mutableStateOf(false) }
    var confirmDriveOff by remember { mutableStateOf(false) }

    val driveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            DriveSync.enable(context, uri)
            announce(context.getString(R.string.drive_on), null)
        }
    }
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
        item(key = "title") { ScreenTitle(stringResource(R.string.tab_settings)) }

        item(key = "appearance") {
            GroupLabel(stringResource(R.string.appearance_title))
            Segmented(
                ThemeMode.entries.map { it.label },
                ThemeMode.entries.indexOf(config.theme),
                { i -> Repo.updateConfig(context) { it.copy(theme = ThemeMode.entries[i]) } },
            )
            SoftText(stringResource(R.string.appearance_note), Modifier.padding(top = 8.dp, start = 4.dp))
        }

        item(key = "drive") {
            GroupLabel(stringResource(R.string.drive_group))
            Panel(padding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TintedIcon(Ico.CLOUD, Palette.Accent, Palette.AccentTint)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(stringResource(R.string.drive_title), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
                        Text(
                            when {
                                !drive.enabled -> stringResource(R.string.drive_off_state)
                                drive.error -> stringResource(R.string.drive_error)
                                drive.lastOk == 0L -> stringResource(R.string.drive_pending)
                                else -> stringResource(R.string.drive_last, stamp(drive.lastOk))
                            },
                            fontSize = 12.5.sp,
                            color = if (drive.enabled && drive.error) Palette.Alert else Palette.Soft,
                        )
                    }
                }
                SoftText(
                    stringResource(if (drive.enabled) R.string.drive_on_text else R.string.drive_off_text, DriveSync.FILE_NAME),
                    Modifier.padding(top = 12.dp),
                )
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (drive.enabled) {
                        PrimaryButton(stringResource(R.string.drive_now), onClick = { DriveSync.schedule(context, 0L) }, modifier = Modifier.weight(1f))
                        SecondaryButton(stringResource(R.string.drive_disable), onClick = { confirmDriveOff = true }, modifier = Modifier.weight(1f))
                    } else {
                        PrimaryButton(stringResource(R.string.drive_enable), onClick = { driveLauncher.launch(DriveSync.FILE_NAME) }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        item(key = "backup") {
            GroupLabel(stringResource(R.string.backup_title))
            Panel(padding = PaddingValues(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TintedIcon(Ico.SHIELD_OK, Palette.Accent, Palette.AccentTint)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(stringResource(R.string.backup_file), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
                        val last = config.lastBackup
                        Text(
                            if (last == 0L) stringResource(R.string.backup_never)
                            else stringResource(R.string.backup_last, Fechas.corta(Instant.ofEpochMilli(last).atZone(ZoneId.systemDefault()).toLocalDate())),
                            fontSize = 12.5.sp,
                            color = Palette.Soft,
                        )
                    }
                }
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton(stringResource(R.string.backup_save), onClick = { backupLauncher.launch("mis-finanzas-copia-${LocalDate.now()}.json") }, modifier = Modifier.weight(1f))
                    SecondaryButton(
                        stringResource(R.string.backup_restore_short),
                        onClick = { restoreLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                        modifier = Modifier.weight(1f),
                    )
                }
                SoftText(stringResource(R.string.backup_note), Modifier.padding(top = 10.dp))
            }
        }

        item(key = "rec") {
            GroupLabel(stringResource(R.string.recurring_title))
            Panel(padding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
                if (recurring.isEmpty()) SoftText(stringResource(R.string.recurring_note), Modifier.padding(vertical = 10.dp))
                val sorted = recurring.sortedBy { it.day }
                sorted.forEachIndexed { i, r ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 10.dp)) {
                        CategoryIcon(r.category, box = 38.dp, icon = 19.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(r.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(stringResource(R.string.recurring_meta, r.day, r.category.label, Pix.label(r.medio, r.pix)), fontSize = 12.5.sp, color = Palette.Soft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            MoneyText(r.signedAmount, color = if (r.type == MovType.IN) Palette.Income else Palette.Ink)
                            Text(
                                stringResource(R.string.remove),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Palette.Accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        Repo.removeRecurring(context, r.id)
                                        announce(context.getString(R.string.recurring_removed)) { Repo.upsertRecurring(context, r) }
                                    }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                            )
                        }
                    }
                    if (i < sorted.lastIndex) HorizontalDivider(color = Palette.Line)
                }
                if (recurring.isNotEmpty()) SoftText(stringResource(R.string.recurring_note), Modifier.padding(vertical = 10.dp))
            }
        }

        item(key = "more") {
            GroupLabel(stringResource(R.string.more_group))
            Panel(padding = PaddingValues(0.dp)) {
                SettingRow(Ico.CARD, stringResource(R.string.medio_default), onClick = { medioMenu = true }) {
                    Box {
                        Text(config.medio.label, fontSize = 14.sp, color = Palette.Soft)
                        DropdownMenu(expanded = medioMenu, onDismissRequest = { medioMenu = false }) {
                            Medio.entries.forEach { md ->
                                DropdownMenuItem(text = { Text(md.label) }, onClick = {
                                    medioMenu = false
                                    Repo.updateConfig(context) { it.copy(medio = md) }
                                })
                            }
                        }
                    }
                }
                HorizontalDivider(color = Palette.Line)
                SettingRow(Ico.FILE, stringResource(R.string.save_csv), onClick = {
                    if (all.isNotEmpty()) saveLauncher.launch("mis-finanzas-${LocalDate.now()}.csv")
                }) { Glyph(Ico.CHEV_R, Palette.Soft, size = 18.dp) }
                HorizontalDivider(color = Palette.Line)
                SettingRow(Ico.CLIPBOARD, stringResource(R.string.copy_csv), onClick = {
                    if (all.isNotEmpty()) {
                        val ok = runCatching {
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm.setPrimaryClip(ClipData.newPlainText("CSV", Csv.build(all)))
                        }.isSuccess
                        announce(context.getString(if (ok) R.string.csv_copied else R.string.fail), null)
                    }
                }) { Glyph(Ico.CHEV_R, Palette.Soft, size = 18.dp) }
            }
            SoftText(stringResource(R.string.movs_count, all.size) + " " + stringResource(R.string.csv_note), Modifier.padding(top = 8.dp, start = 4.dp))
        }

        item(key = "store") {
            GroupLabel(stringResource(R.string.store_title))
            SoftText(stringResource(R.string.store_text), Modifier.padding(start = 4.dp))
        }
    }

    if (confirmDriveOff) {
        AlertDialog(
            onDismissRequest = { confirmDriveOff = false },
            title = { Text(stringResource(R.string.drive_off_title)) },
            text = { Text(stringResource(R.string.drive_off_confirm)) },
            confirmButton = {
                Button(onClick = {
                    confirmDriveOff = false
                    DriveSync.disable(context)
                    announce(context.getString(R.string.drive_off_done), null)
                }) { Text(stringResource(R.string.drive_disable)) }
            },
            dismissButton = { TextButton(onClick = { confirmDriveOff = false }) { Text(stringResource(R.string.cancel)) } },
        )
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

@Composable
private fun GroupLabel(text: String) {
    Text(
        text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = Palette.Soft,
        modifier = Modifier.padding(start = 4.dp, top = 22.dp, bottom = 8.dp),
    )
}

@Composable
private fun SettingRow(icon: String, label: String, onClick: () -> Unit, trailing: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(icon, Palette.Soft, size = 20.dp)
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        trailing()
    }
}

private val STAMP = DateTimeFormatter.ofPattern("HH:mm")

/** "hoy 14:32", "ayer 09:10" o "18/12 20:05". */
@Composable
private fun stamp(millis: Long): String {
    val t = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val d = t.toLocalDate()
    val today = LocalDate.now()
    val day = when (d) {
        today -> stringResource(R.string.today).lowercase()
        today.minusDays(1) -> stringResource(R.string.yesterday).lowercase()
        else -> Fechas.diaMes(d)
    }
    return "$day ${t.format(STAMP)}"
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
