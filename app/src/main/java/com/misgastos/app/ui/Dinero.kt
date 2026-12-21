package com.misgastos.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.misgastos.app.R
import com.misgastos.app.core.Accounts
import com.misgastos.app.core.BalanceBase
import com.misgastos.app.core.Card
import com.misgastos.app.core.DailyGoal
import com.misgastos.app.core.Fechas
import com.misgastos.app.core.Finance
import com.misgastos.app.core.Goals
import com.misgastos.app.core.Medio
import com.misgastos.app.core.Money
import com.misgastos.app.core.Movement
import com.misgastos.app.data.Repo
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

private fun iconOf(m: Medio): String = when (m) {
    Medio.EFECTIVO -> Ico.COINS
    Medio.NUBANK_CREDITO -> Ico.CARD
    else -> Ico.BANK
}

// ───────────────────────── Tu dinero hoy ─────────────────────────

/** Saldo de efectivo y de cada cuenta, lo que debes de la tarjeta y lo que te queda si la pagas. */
@Composable
fun MoneyCard(modifier: Modifier = Modifier, announce: Announce? = null) {
    val context = LocalContext.current
    val all by Repo.movements.collectAsState()
    val config by Repo.config.collectAsState()
    val balances = remember(all, config.balances) { Accounts.all(all, config.balances) }
    val total = balances.values.sum()
    val usesCredit = remember(all) { Card.usesCredit(all) }
    val cardPending = remember(all) { Card.pending(all) }
    var adjusting by remember { mutableStateOf<Medio?>(null) }
    var moving by remember { mutableStateOf(false) }

    Panel(modifier, padding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.money_title), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
                Text(stringResource(R.string.money_total), fontSize = 12.5.sp, color = Palette.Soft)
            }
            MoneyText(Money.format(total), color = if (total < 0) Palette.Alert else Palette.Ink, size = 22.sp)
        }
        Spacer(Modifier.height(6.dp))
        Accounts.ALL.forEachIndexed { i, medio ->
            val v = balances[medio] ?: 0L
            val hasBase = config.balances.containsKey(medio.key)
            Row(
                Modifier.fillMaxWidth().clickable { adjusting = medio }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TintedIcon(iconOf(medio), Palette.Accent, Palette.AccentTint, box = 34.dp, icon = 17.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(medio.label, fontSize = 14.sp, color = Palette.Ink)
                    if (!hasBase) Text(stringResource(R.string.money_set_real), fontSize = 11.5.sp, color = Palette.Warn)
                }
                MoneyText(Money.format(v), color = if (v < 0) Palette.Alert else Palette.Ink, size = 15.sp)
            }
            if (i < Accounts.ALL.lastIndex) HorizontalDivider(color = Palette.Line)
        }
        if (usesCredit) {
            HorizontalDivider(color = Palette.Line)
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                TintedIcon(Ico.CARD, Palette.Warn, Palette.WarnTint, box = 34.dp, icon = 17.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(stringResource(R.string.card_pending), fontSize = 14.sp, color = Palette.Ink)
                    Text(
                        stringResource(R.string.money_after_card, Money.format(total - cardPending)),
                        fontSize = 11.5.sp,
                        color = if (total - cardPending < 0) Palette.Alert else Palette.Soft,
                    )
                }
                MoneyText("− " + Money.format(cardPending), color = if (cardPending > 0) Palette.Warn else Palette.Soft, size = 15.sp)
            }
        }
        TextButton(onClick = { moving = true }, contentPadding = PaddingValues(horizontal = 0.dp)) {
            Glyph(Ico.REPEAT, Palette.Accent, size = 18.dp)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.money_move), color = Palette.Accent, fontWeight = FontWeight.SemiBold)
        }
    }

    adjusting?.let { medio ->
        AdjustBalanceDialog(
            medio = medio,
            current = balances[medio] ?: 0L,
            onDismiss = { adjusting = null },
            onSave = { cents ->
                adjusting = null
                val before = config.balances
                Repo.updateConfig(context) { it.copy(balances = it.balances + (medio.key to BalanceBase(cents, System.currentTimeMillis()))) }
                announce?.invoke(context.getString(R.string.money_saved, medio.label)) {
                    Repo.updateConfig(context) { it.copy(balances = before) }
                }
            },
        )
    }
    if (moving) {
        TransferDialog(
            onDismiss = { moving = false },
            onSave = { from, to, cents ->
                moving = false
                val pair = Accounts.transfer(from, to, cents, LocalDate.now(), System.currentTimeMillis(), UUID.randomUUID().toString())
                pair.forEach { Repo.upsert(context, it) }
                announce?.invoke(context.getString(R.string.money_moved, Money.format(cents), from.label, to.label)) {
                    pair.forEach { Repo.remove(context, it.id) }
                }
            },
        )
    }
}

@Composable
private fun AdjustBalanceDialog(medio: Medio, current: Long, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    var cents by remember { mutableLongStateOf(current.coerceAtLeast(0L)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.money_adjust_title, medio.label)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftText(stringResource(if (medio == Medio.EFECTIVO) R.string.money_adjust_cash else R.string.money_adjust_bank))
                MoneyField(null, cents, medio.key, { cents = it }, Modifier.fillMaxWidth(), placeholder = "0,00")
            }
        },
        confirmButton = { TextButton(onClick = { onSave(cents) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun TransferDialog(onDismiss: () -> Unit, onSave: (Medio, Medio, Long) -> Unit) {
    var from by remember { mutableStateOf(Medio.NUBANK) }
    var to by remember { mutableStateOf(Medio.EFECTIVO) }
    var cents by remember { mutableLongStateOf(0L) }
    val ok = from != to && cents > 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.money_move)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SoftText(stringResource(R.string.money_move_note))
                Text(stringResource(R.string.money_from), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Palette.Soft)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Accounts.ALL.forEach { m -> ChoiceChip(m.label, m == from, { from = m; if (to == m) to = Accounts.ALL.first { it != m } }) }
                }
                Text(stringResource(R.string.money_to), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Palette.Soft)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Accounts.ALL.filter { it != from }.forEach { m -> ChoiceChip(m.label, m == to, { to = m }) }
                }
                MoneyField(stringResource(R.string.amount), cents, "tr", { cents = it }, Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = { onSave(from, to, cents) }, enabled = ok) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Al tocar un paso entre cuentas en la lista: se muestra y se puede borrar (los dos lados). */
@Composable
fun TransferInfoDialog(m: Movement, onDismiss: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.money_move)) },
        text = {
            Text(
                stringResource(R.string.money_move_info, Money.format(m.cents), m.note, Fechas.diaLargo(m.date)),
                color = Palette.Ink,
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
        dismissButton = { TextButton(onClick = onDelete) { Text(stringResource(R.string.delete), color = Palette.Alert) } },
    )
}


// ───────────────────────── Meta diaria ─────────────────────────

/** Resumen de la meta para Inicio. */
@Composable
fun GoalCard(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val all by Repo.movements.collectAsState()
    val config by Repo.config.collectAsState()
    val today = LocalDate.now()
    val g = remember(all, config.proj, config.goal, today) { Goals.daily(all, config.proj, config.goal, today) }
    Panel(modifier.clickable(onClick = onOpen), padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TintedIcon(Ico.BRIEF, Palette.Accent, Palette.AccentTint, box = 34.dp, icon = 17.dp)
            Text(
                stringResource(R.string.goal_title),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Palette.Ink,
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            )
            Glyph(Ico.CHEV_R, Palette.Soft, size = 18.dp)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GoalTile(stringResource(R.string.goal_cover), g.perDay, g.remaining == 0L, Modifier.weight(1f))
            GoalTile(stringResource(R.string.goal_extra, config.goal.extraPct), g.perDayExtra, g.remainingExtra == 0L, Modifier.weight(1f))
        }
        SoftText(goalFooter(g), Modifier.padding(top = 10.dp), size = 12.5.sp)
    }
}

@Composable
private fun goalFooter(g: DailyGoal): String = when {
    g.remaining == 0L -> stringResource(R.string.goal_covered, Money.format(g.earned))
    g.daysLeft == 0 -> stringResource(R.string.goal_no_days, Money.format(g.remaining))
    else -> stringResource(R.string.goal_footer, Money.format(g.remaining), g.daysLeft)
}

@Composable
private fun GoalTile(label: String, perDay: Long, done: Boolean, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(16.dp), color = Palette.Panel2, modifier = modifier) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(label, fontSize = 11.5.sp, color = Palette.Soft, maxLines = 2, lineHeight = 15.sp)
            if (done) {
                Text("✓ " + stringResource(R.string.goal_done), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Palette.Income, modifier = Modifier.padding(top = 4.dp))
            } else {
                MoneyText(Money.format(perDay), size = 20.sp, color = Palette.Ink, modifier = Modifier.padding(top = 2.dp))
                Text(stringResource(R.string.goal_per_day), fontSize = 11.5.sp, color = Palette.Soft)
            }
        }
    }
}

/** Pestaña Planificar → Metas: meta diaria, detalle y parámetros. */
@Composable
fun MetasContent() {
    val context = LocalContext.current
    val all by Repo.movements.collectAsState()
    val config by Repo.config.collectAsState()
    val today = LocalDate.now()
    val gp = config.goal
    val g = remember(all, config.proj, gp, today) { Goals.daily(all, config.proj, gp, today) }
    val real = remember(all) { Finance.realMonthlyAverage(all, YearMonth.from(today)) }
    val extraMonth = g.needExtra - g.need

    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenPadding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "tiles") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GoalTile(stringResource(R.string.goal_cover), g.perDay, g.remaining == 0L, Modifier.weight(1f))
                GoalTile(stringResource(R.string.goal_extra, gp.extraPct), g.perDayExtra, g.remainingExtra == 0L, Modifier.weight(1f))
            }
            SoftText(goalFooter(g), Modifier.padding(top = 10.dp))
        }
        if (real != null && real.first > config.proj.spend) {
            item(key = "warn") {
                Surface(color = Palette.WarnTint, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(stringResource(R.string.goal_real_higher, Money.format(real.first), Money.format(config.proj.spend)), color = Palette.Ink, fontSize = 13.5.sp)
                        TextButton(
                            onClick = { Repo.updateConfig(context) { it.copy(proj = it.proj.copy(spend = real.first)) } },
                            contentPadding = PaddingValues(0.dp),
                        ) { Text(stringResource(R.string.use_real), color = Palette.Accent, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
        item(key = "detail") {
            SectionTitle(stringResource(R.string.goal_how))
            Panel(padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                DetailRow(stringResource(R.string.goal_need), Money.format(g.need))
                DetailRow(stringResource(R.string.goal_earned), "− " + Money.format(g.earned))
                if (g.expected > 0) DetailRow(stringResource(R.string.goal_expected), "− " + Money.format(g.expected))
                DetailRow(stringResource(R.string.goal_remaining), Money.format(g.remaining), strong = true)
                DetailRow(stringResource(R.string.goal_days_left), g.daysLeft.toString())
                DetailRow(stringResource(R.string.goal_month_fixed), Money.format(g.monthPerDay) + " / " + Money.format(g.monthPerDayExtra), last = true)
            }
            SoftText(stringResource(R.string.goal_note), Modifier.padding(top = 8.dp))
        }
        item(key = "extra") {
            SectionTitle(stringResource(R.string.goal_extra_title, gp.extraPct))
            Panel {
                Text(stringResource(R.string.goal_extra_month, Money.format(extraMonth)), fontSize = 14.sp, color = Palette.Ink)
                SoftText(stringResource(R.string.goal_extra_advice, Money.format(g.need * 3)), Modifier.padding(top = 6.dp))
            }
        }
        item(key = "params") {
            SectionTitle(stringResource(R.string.goal_params))
            Panel {
                Text(stringResource(R.string.goal_workdays), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Palette.Soft)
                val dayOpts = listOf(5, 6, 7)
                Segmented(
                    listOf(stringResource(R.string.goal_d5), stringResource(R.string.goal_d6), stringResource(R.string.goal_d7)),
                    dayOpts.indexOf(gp.workDays).coerceAtLeast(0),
                    { i -> Repo.updateConfig(context) { it.copy(goal = it.goal.copy(workDays = dayOpts[i])) } },
                    Modifier.padding(top = 8.dp, bottom = 14.dp),
                )
                Text(stringResource(R.string.goal_pct), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Palette.Soft)
                Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 15, 20, 30, 50).forEach { pct ->
                        ChoiceChip("$pct %", gp.extraPct == pct, { Repo.updateConfig(context) { it.copy(goal = it.goal.copy(extraPct = pct)) } })
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String, strong: Boolean = false, last: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.5.sp, color = if (strong) Palette.Ink else Palette.Soft, fontWeight = if (strong) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f))
        MoneyText(value, size = if (strong) 16.sp else 14.sp, color = Palette.Ink)
    }
    if (!last) HorizontalDivider(color = Palette.Line)
}
