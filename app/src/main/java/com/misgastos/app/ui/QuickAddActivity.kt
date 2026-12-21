package com.misgastos.app.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.misgastos.app.R
import com.misgastos.app.data.Repo
import kotlinx.coroutines.launch

/** Registro rápido que abre el botón + del widget, encima de la pantalla de inicio. */
class QuickAddActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Repo.init(this)
        setContent {
            AppTheme {
                QuickAddSheet(onFinish = { finish() })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickAddSheet(onFinish: () -> Unit) {
    val context = LocalContext.current
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onFinish,
        sheetState = state,
        containerColor = Palette.Sheet,
        scrimColor = Color.Black.copy(alpha = 0.5f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Palette.Line) },
    ) {
        AddSheetContent(
            onAdded = { m ->
                Toast.makeText(
                    context,
                    context.getString(R.string.added, m.signedAmount, m.category.label),
                    Toast.LENGTH_SHORT,
                ).show()
                scope.launch { state.hide() }.invokeOnCompletion { onFinish() }
            },
            onMoreOptions = null,
        )
    }
}
