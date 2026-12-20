package com.misgastos.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.misgastos.app.R
import com.misgastos.app.core.Fechas
import com.misgastos.app.core.MovType
import com.misgastos.app.core.Money
import com.misgastos.app.core.Movement
import com.misgastos.app.core.Totals
import com.misgastos.app.data.Repo
import java.time.YearMonth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Repo.init(this)
        setContent {
            AppTheme {
                MainScreen()
            }
        }
    }
}

/** Qué abrir en el formulario: un movimiento existente o uno nuevo (null). */
private class EditorRequest(val movement: Movement?)

@Composable
fun MainScreen() {
    val context = LocalContext.current
    val all by Repo.movements.collectAsState()
    var month by remember { mutableStateOf(YearMonth.now()) }
    var editor by remember { mutableStateOf<EditorRequest?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val monthList = remember(all, month) {
        all.filter { YearMonth.from(it.date) == month }
            .sortedWith(compareByDescending<Movement> { it.date }.thenByDescending { it.ts })
    }
    val byDay = remember(monthList) { monthList.groupBy { it.date } }
    val income = Totals.income(monthList)
    val expense = Totals.expense(monthList)
    val balance = income - expense

    fun announce(message: String, onUndo: () -> Unit) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = message,
                actionLabel = context.getString(R.string.undo),
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        ) {
            item(key = "title") {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Medium,
                )
            }
            item(key = "month") {
                MonthNav(month, onPrev = { month = month.minusMonths(1) }, onNext = { month = month.plusMonths(1) })
            }
            item(key = "hero") {
                Hero(month, balance, income, expense)
            }
            item(key = "quick") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        QuickEntry(
                            autoFocus = false,
                            onAdded = { m ->
                                month = YearMonth.from(m.date)
                                announce(context.getString(R.string.added, m.signedAmount, m.category.label)) {
                                    Repo.remove(context, m.id)
                                }
                            },
                        )
                        TextButton(onClick = { editor = EditorRequest(null) }) {
                            Text(stringResource(R.string.full_form))
                        }
                    }
                }
            }

            if (monthList.isEmpty()) {
                item(key = "empty") {
                    Text(
                        stringResource(R.string.no_movs),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            } else {
                byDay.forEach { (day, dayMovs) ->
                    item(key = "day-$day") {
                        Text(
                            Fechas.diaLargo(day),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 20.dp, bottom = 4.dp),
                        )
                    }
                    items(dayMovs, key = { it.id }) { m ->
                        MovementRow(m, onClick = { editor = EditorRequest(m) })
                    }
                }
            }
        }
    }

    editor?.let { req ->
        MovementDialog(
            initial = req.movement,
            onDismiss = { editor = null },
            onSave = { m ->
                val old = req.movement
                editor = null
                Repo.upsert(context, m)
                month = YearMonth.from(m.date)
                if (old == null) {
                    announce(context.getString(R.string.added, m.signedAmount, m.category.label)) {
                        Repo.remove(context, m.id)
                    }
                } else {
                    announce(context.getString(R.string.saved)) { Repo.upsert(context, old) }
                }
            },
            onDelete = { old ->
                editor = null
                Repo.remove(context, old.id)
                announce(context.getString(R.string.deleted)) { Repo.upsert(context, old) }
            },
        )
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
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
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
private fun Hero(month: YearMonth, balance: Long, income: Long, expense: Long) {
    Column(Modifier.padding(top = 12.dp)) {
        Text(
            stringResource(R.string.balance_of, Fechas.mes(month.monthValue)),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            Money.format(balance),
            fontSize = 44.sp,
            fontWeight = FontWeight.Light,
            maxLines = 1,
            color = if (balance < 0) Palette.Rose else Color.White,
            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                stringResource(R.string.entered),
                (if (income > 0) "+ " else "") + Money.format(income),
                Palette.Mint,
                Modifier.weight(1f),
            )
            StatCard(
                stringResource(R.string.spent),
                (if (expense > 0) "− " else "") + Money.format(expense),
                Color.White,
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            Text(value, color = color, fontSize = 20.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

@Composable
private fun MovementRow(m: Movement, onClick: () -> Unit) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(m.title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    m.category.label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                m.signedAmount,
                color = if (m.type == MovType.IN) Palette.Mint else Color.White,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
    }
}
