package com.misgastos.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.misgastos.app.R
import com.misgastos.app.core.Debt
import com.misgastos.app.core.Money
import java.util.UUID

/** Formulario para agregar ([initial] = null), editar o borrar una deuda. */
@Composable
fun DebtDialog(
    initial: Debt?,
    onDismiss: () -> Unit,
    onSave: (Debt) -> Unit,
    onDelete: (Debt) -> Unit,
) {
    var creditor by remember { mutableStateOf(initial?.creditor ?: "") }
    var balance by remember { mutableStateOf(initial?.balance?.let(Money::forInput) ?: "") }
    var installment by remember { mutableStateOf(initial?.installment?.takeIf { it > 0 }?.let(Money::forInput) ?: "") }
    var dueDay by remember { mutableStateOf(initial?.dueDay?.takeIf { it > 0 }?.toString() ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    val needName = stringResource(R.string.err_creditor)
    val badAmount = stringResource(R.string.err_amount)

    fun save() {
        val name = creditor.trim()
        if (name.isEmpty()) { error = needName; return }
        val bal = if (balance.isBlank()) 0L else Money.parse(balance)
        val inst = if (installment.isBlank()) 0L else Money.parse(installment)
        if (bal == null || inst == null) { error = badAmount; return }
        onSave(
            Debt(
                id = initial?.id ?: UUID.randomUUID().toString(),
                creditor = name.take(60),
                balance = bal,
                installment = inst,
                dueDay = (dueDay.trim().toIntOrNull() ?: 0).coerceIn(0, 31),
                note = note.trim().take(80),
            ),
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    stringResource(if (initial == null) R.string.add_debt else R.string.edit_debt),
                    style = MaterialTheme.typography.titleMedium,
                )
                OutlinedTextField(
                    value = creditor,
                    onValueChange = { creditor = it.take(60); error = null },
                    label = { Text(stringResource(R.string.creditor)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = balance,
                    onValueChange = { balance = it; error = null },
                    label = { Text(stringResource(R.string.debt_balance)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = installment,
                        onValueChange = { installment = it; error = null },
                        label = { Text(stringResource(R.string.debt_installment)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = dueDay,
                        onValueChange = { v -> dueDay = v.filter(Char::isDigit).take(2) },
                        label = { Text(stringResource(R.string.debt_due)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(80) },
                    label = { Text(stringResource(R.string.note)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Row(verticalAlignment = Alignment.CenterVertically) {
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
