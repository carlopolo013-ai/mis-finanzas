package com.misgastos.app.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.misgastos.app.R
import com.misgastos.app.data.Repo

/** Ventanita de registro rápido que abre el botón "+ Registrar" del widget. */
class QuickAddActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Repo.init(this)
        setContent {
            AppTheme {
                QuickAddDialog(onFinish = { finish() })
            }
        }
    }
}

@Composable
private fun QuickAddDialog(onFinish: () -> Unit) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onFinish,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(stringResource(R.string.quick_title), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                QuickEntry(
                    autoFocus = true,
                    onAdded = { m ->
                        Toast.makeText(
                            context,
                            context.getString(R.string.added, m.signedAmount, m.category.label),
                            Toast.LENGTH_SHORT,
                        ).show()
                        onFinish()
                    },
                )
            }
        }
    }
}
