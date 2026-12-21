package com.misgastos.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.misgastos.app.R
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
 * Campo de registro rápido: "-45 supermercado" (salida) o "+100 sueldo" (entrada).
 * Lo usan la pantalla principal y la ventanita que abre el widget.
 */
@Composable
fun QuickEntry(
    autoFocus: Boolean,
    onAdded: (Movement) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    val noAmount = stringResource(R.string.err_no_amount)
    val needSign = stringResource(R.string.err_need_sign)

    val preview = remember(text) {
        (Parser.parseLine(text, LocalDate.now(), Repo.config.value.medio) as? ParseResult.Ok)?.entry
    }

    fun submit() {
        when (val r = Parser.parseLine(text, LocalDate.now(), Repo.config.value.medio)) {
            is ParseResult.Ok -> {
                val e = r.entry
                val m = Movement(
                    id = UUID.randomUUID().toString(),
                    type = e.type,
                    cents = e.cents,
                    category = e.category,
                    date = e.date,
                    note = e.note,
                    ts = System.currentTimeMillis(),
                    medio = e.medio,
                )
                Repo.upsert(context, m)
                text = ""
                error = null
                onAdded(m)
            }
            ParseResult.NoAmount -> error = noAmount
            ParseResult.NeedSign -> error = needSign
        }
    }

    LaunchedEffect(Unit) {
        if (autoFocus) {
            delay(150)
            runCatching { focus.requestFocus() }
            keyboard?.show()
        }
    }

    Row(modifier = modifier, verticalAlignment = Alignment.Top) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; error = null },
            modifier = Modifier.weight(1f).focusRequester(focus),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.quick_hint), maxLines = 1) },
            isError = error != null,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            supportingText = {
                val msg = error
                if (msg != null) {
                    Text(msg)
                } else if (preview != null) {
                    val label = stringResource(
                        if (preview.type == MovType.IN) R.string.preview_in else R.string.preview_out,
                        Money.format(preview.cents),
                        "${preview.category.label} · ${preview.medio.label}",
                    )
                    Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
        Spacer(Modifier.width(8.dp))
        Button(onClick = { submit() }, modifier = Modifier.height(56.dp)) {
            Text(stringResource(R.string.add))
        }
    }
}
