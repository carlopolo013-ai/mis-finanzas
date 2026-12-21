package com.misgastos.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.misgastos.app.R
import com.misgastos.app.core.Accounts
import com.misgastos.app.core.Movement
import com.misgastos.app.core.Recurring
import com.misgastos.app.data.DriveSync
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
                    window.navigationBarColor = colors.nav.toArgb()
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
        // Por si la última copia a Drive falló (sin internet, por ejemplo).
        if (DriveSync.status.value.error) DriveSync.schedule(this, 0L)
    }
}

private enum class Tab(val label: Int, val icon: String) {
    INICIO(R.string.tab_home, Ico.HOME),
    MOVIMIENTOS(R.string.tab_movs, Ico.LIST),
    PLANIFICAR(R.string.tab_plan, Ico.CALENDAR),
    AJUSTES(R.string.tab_settings, Ico.SLIDERS),
}

/** Qué abrir en el formulario de movimiento: uno existente o uno nuevo (null). */
private class EditorRequest(val movement: Movement?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var planSeg by rememberSaveable { mutableIntStateOf(0) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var editor by remember { mutableStateOf<EditorRequest?>(null) }
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
        containerColor = Palette.Bg,
        snackbarHost = {
            SnackbarHost(snackbar) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    actionColor = MaterialTheme.colorScheme.inversePrimary,
                )
            }
        },
        bottomBar = {
            BottomNav(selected = tabIndex, onSelect = { tabIndex = it }, onAdd = { sheetOpen = true })
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                Tab.INICIO -> InicioTab(
                    month = month,
                    onMonth = { month = it },
                    openEditor = openEditor,
                    onSeeAll = { tabIndex = Tab.MOVIMIENTOS.ordinal },
                    onGoToSettings = { tabIndex = Tab.AJUSTES.ordinal },
                    onGoToGoals = { planSeg = 2; tabIndex = Tab.PLANIFICAR.ordinal },
                    announce = announce,
                )
                Tab.MOVIMIENTOS -> MovimientosTab(month, { month = it }, openEditor)
                Tab.PLANIFICAR -> PlanificarTab(announce, planSeg) { planSeg = it }
                Tab.AJUSTES -> AjustesTab(announce)
            }
        }
    }

    if (sheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { sheetOpen = false },
            sheetState = sheetState,
            containerColor = Palette.Sheet,
            scrimColor = Color.Black.copy(alpha = if (LocalAppColors.current.dark) 0.6f else 0.4f),
            dragHandle = { BottomSheetDefaults.DragHandle(color = Palette.Line) },
        ) {
            AddSheetContent(
                onAdded = { m ->
                    scope.launch { sheetState.hide() }.invokeOnCompletion { sheetOpen = false }
                    month = YearMonth.from(m.date)
                    announce(context.getString(R.string.added, m.signedAmount, m.category.label)) {
                        Repo.remove(context, m.id)
                    }
                },
                onMoreOptions = {
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        sheetOpen = false
                        editor = EditorRequest(null)
                    }
                },
            )
        }
    }

    val transfer = editor?.movement?.takeIf { it.category.isTransfer }
    if (transfer != null) {
        TransferInfoDialog(
            m = transfer,
            onDismiss = { editor = null },
            onDelete = {
                editor = null
                val ids = Accounts.transferPair(transfer)
                val old = Repo.movements.value.filter { it.id in ids }
                ids.forEach { Repo.remove(context, it) }
                announce(context.getString(R.string.deleted)) { old.forEach { Repo.upsert(context, it) } }
            },
        )
    }
    editor?.takeIf { transfer == null }?.let { req ->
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
                        pix = m.pix,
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

/** Barra inferior: dos pestañas, el botón + grande en el centro y dos pestañas más. */
@Composable
private fun BottomNav(selected: Int, onSelect: (Int) -> Unit, onAdd: () -> Unit) {
    Surface(color = Palette.Nav, border = BorderStroke(1.dp, Palette.Line)) {
        Row(
            Modifier.fillMaxWidth().height(76.dp).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.take(2).forEach { t -> NavItem(t, t.ordinal == selected) { onSelect(t.ordinal) } }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                val label = stringResource(R.string.add_movement)
                Box(
                    Modifier
                        .size(58.dp)
                        .shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = Palette.Accent, spotColor = Palette.Accent)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Palette.Accent)
                        .clickable(role = Role.Button, onClick = onAdd)
                        .semantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) { Glyph(Ico.PLUS, Palette.OnAccent, size = 28.dp, stroke = 2.4f) }
            }
            Tab.entries.drop(2).forEach { t -> NavItem(t, t.ordinal == selected) { onSelect(t.ordinal) } }
        }
    }
}

@Composable
private fun RowScope.NavItem(t: Tab, on: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { selected = on }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(width = 56.dp, height = 30.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(if (on) Palette.AccentTint else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) { Glyph(t.icon, if (on) Palette.Ink else Palette.Soft, size = 22.dp) }
        Text(
            stringResource(t.label),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (on) Palette.Ink else Palette.Soft,
            maxLines = 1,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
