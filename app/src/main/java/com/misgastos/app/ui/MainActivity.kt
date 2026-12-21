package com.misgastos.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.misgastos.app.R
import com.misgastos.app.core.Movement
import com.misgastos.app.core.Recurring
import com.misgastos.app.data.Repo
import java.time.YearMonth
import java.util.UUID
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Repo.init(this)
        setContent {
            AppTheme {
                // Barra de estado y de navegación del sistema con los colores del tema.
                val colors = LocalAppColors.current
                val view = LocalView.current
                SideEffect {
                    window.statusBarColor = colors.bg.toArgb()
                    window.navigationBarColor = colors.panel.toArgb()
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = !colors.dark
                        isAppearanceLightNavigationBars = !colors.dark
                    }
                }
                MainScreen()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Repo.applyDue(this)
    }
}

private enum class Tab(val label: Int, val glyph: String) {
    RESUMEN(R.string.tab_summary, "📊"),
    MOVIMIENTOS(R.string.tab_movs, "🧾"),
    DEUDAS(R.string.tab_debts, "💳"),
    PROYECCION(R.string.tab_proj, "📈"),
    DATOS(R.string.tab_data, "💾"),
}

/** Qué abrir en el formulario de movimiento: uno existente o uno nuevo (null). */
private class EditorRequest(val movement: Movement?)

@Composable
fun MainScreen() {
    val context = LocalContext.current
    var tabIndex by rememberSaveable { mutableStateOf(0) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var editor by remember { mutableStateOf<EditorRequest?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val tab = Tab.entries[tabIndex]

    val announce: Announce = { message, onUndo ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = message,
                actionLabel = if (onUndo != null) context.getString(R.string.undo) else null,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) onUndo?.invoke()
        }
    }
    val openEditor: (Movement?) -> Unit = { m -> editor = EditorRequest(m) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = Palette.Panel) {
                Tab.entries.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = i == tabIndex,
                        onClick = { tabIndex = i },
                        icon = { Text(t.glyph, fontSize = 20.sp) },
                        label = { Text(stringResource(t.label), fontSize = 11.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedTextColor = Palette.Accent,
                            unselectedTextColor = Palette.Soft,
                            indicatorColor = Palette.Panel2,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                Tab.RESUMEN -> ResumenTab(month, { month = it }, announce, openEditor, onGoToData = { tabIndex = Tab.DATOS.ordinal })
                Tab.MOVIMIENTOS -> MovimientosTab(month, { month = it }, announce, openEditor)
                Tab.DEUDAS -> DeudasTab(announce)
                Tab.PROYECCION -> ProyeccionTab()
                Tab.DATOS -> DatosTab(announce)
            }
        }
    }

    editor?.let { req ->
        MovementDialog(
            initial = req.movement,
            onDismiss = { editor = null },
            onSave = { m, repeat ->
                val old = req.movement
                editor = null
                Repo.upsert(context, m)
                val rec = if (repeat && old == null) {
                    Recurring(
                        id = UUID.randomUUID().toString(),
                        type = m.type,
                        cents = m.cents,
                        category = m.category,
                        note = m.note,
                        medio = m.medio,
                        day = m.date.dayOfMonth,
                        startMonth = YearMonth.from(m.date),
                        lastApplied = YearMonth.from(m.date),
                    ).also { Repo.upsertRecurring(context, it) }
                } else null
                if (Repo.config.value.medio != m.medio) {
                    Repo.updateConfig(context) { it.copy(medio = m.medio) }
                }
                month = YearMonth.from(m.date)
                if (old == null) {
                    announce(context.getString(R.string.added, m.signedAmount, m.category.label)) {
                        Repo.remove(context, m.id)
                        if (rec != null) {
                            Repo.removeRecurring(context, rec.id)
                            Repo.movements.value.filter { it.id.startsWith(Recurring.ID_PREFIX + rec.id) }
                                .forEach { Repo.remove(context, it.id) }
                        }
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
