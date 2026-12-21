package com.misgastos.app.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.misgastos.app.R
import com.misgastos.app.core.Category
import com.misgastos.app.core.Fechas
import com.misgastos.app.core.Medio
import com.misgastos.app.core.MovType
import com.misgastos.app.core.Money
import com.misgastos.app.core.Movement
import com.misgastos.app.core.Pix
import com.misgastos.app.data.Repo
import java.time.LocalDate
import java.util.UUID

/** Formulario completo para crear un movimiento ([initial] = null) o editar/borrar uno existente. */
@Composable
fun MovementDialog(
    initial: Movement?,
    onDismiss: () -> Unit,
    onSave: (movement: Movement, repeatMonthly: Boolean) -> Unit,
    onDelete: (Movement) -> Unit,
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf(initial?.type ?: MovType.OUT) }
    var amount by remember { mutableStateOf(initial?.let { Money.forInput(it.cents) } ?: "") }
    var date by remember { mutableStateOf(initial?.date ?: LocalDate.now()) }
    var category by remember { mutableStateOf(initial?.category ?: Category.SUPERMERCADO) }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var medio by remember { mutableStateOf(initial?.medio ?: Repo.config.value.medio) }
    var medioMenuOpen by remember { mutableStateOf(false) }
    var pix by remember { mutableStateOf(initial?.pix ?: false) }
    var repeat by remember { mutableStateOf(false) }

    val invalidAmount = stringResource(R.string.err_amount)

    fun changeType(t: MovType) {
        if (t == type) return
        type = t
        if (category.type != t) category = if (t == MovType.OUT) Category.SUPERMERCADO else Category.TRABAJO
    }

    fun save() {
        val digits = amount.trim().trimStart('+', '-', '\u2212')
        val cents = Money.parse(digits)
        if (cents == null || cents <= 0L) {
            error = invalidAmount
            return
        }
        onSave(
            Movement(
                id = initial?.id ?: UUID.randomUUID().toString(),
                type = type,
                cents = cents,
                category = category,
                date = date,
                note = note.trim(),
                ts = initial?.ts ?: System.currentTimeMillis(),
                medio = medio,
                pix = pix && medio != Medio.EFECTIVO,
            ),
            repeat,
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(if (initial == null) R.string.new_movement else R.string.edit_movement),
                    style = MaterialTheme.typography.titleMedium,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TypeButton(R.string.type_out, type == MovType.OUT) { changeType(MovType.OUT) }
                    TypeButton(R.string.type_in, type == MovType.IN) { changeType(MovType.IN) }
                }

                OutlinedTextField(
                    value = amount,
                    onValueChange = { v ->
                        // Escribir "-" o "+" delante también cambia el tipo.
                        when (v.trim().firstOrNull()) {
                            '-', '\u2212' -> changeType(MovType.OUT)
                            '+' -> changeType(MovType.IN)
                            else -> Unit
                        }
                        amount = v
                        error = null
                    },
                    label = { Text(stringResource(R.string.amount_label)) },
                    singleLine = true,
                    isError = error != null,
                    supportingText = { error?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(120) },
                    label = { Text(stringResource(R.string.name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Box {
                    OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("${stringResource(R.string.category_label)}: ${category.label}")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        Category.forType(type).forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.label) },
                                onClick = { category = c; menuOpen = false },
                            )
                        }
                    }
                }

                Box {
                    OutlinedButton(onClick = { medioMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("${stringResource(R.string.medio_label)}: ${medio.label}")
                    }
                    DropdownMenu(expanded = medioMenuOpen, onDismissRequest = { medioMenuOpen = false }) {
                        Medio.entries.forEach { md ->
                            DropdownMenuItem(
                                text = { Text(md.label) },
                                onClick = { medio = md; medioMenuOpen = false; if (md == Medio.EFECTIVO) pix = false },
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.pix_label), modifier = Modifier.weight(1f))
                    Switch(checked = pix, onCheckedChange = {
                        pix = it
                        if (it) medio = Pix.medioFor(medio)
                    })
                }

                OutlinedButton(
                    onClick = {
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> date = LocalDate.of(y, m + 1, d) },
                            date.year,
                            date.monthValue - 1,
                            date.dayOfMonth,
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("${stringResource(R.string.date_label)}: ${Fechas.corta(date)}")
                }

                if (initial == null) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.repeat_monthly, date.dayOfMonth),
                            modifier = Modifier.weight(1f),
                        )
                        Switch(checked = repeat, onCheckedChange = { repeat = it })
                    }
                } else if (initial.isFromRecurring) {
                    Text(
                        stringResource(R.string.from_recurring),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    if (initial != null) {
                        TextButton(onClick = { onDelete(initial) }) {
                            Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    Button(onClick = { save() }) { Text(stringResource(R.string.save)) }
                }
            }
        }
    }
}

@Composable
private fun RowScope.TypeButton(label: Int, selected: Boolean, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick, modifier = Modifier.weight(1f)) { Text(stringResource(label)) }
    } else {
        OutlinedButton(onClick = onClick, modifier = Modifier.weight(1f)) { Text(stringResource(label)) }
    }
}
