package com.misgastos.app.data

import android.content.Context
import com.misgastos.app.core.Category
import com.misgastos.app.core.BalanceBase
import com.misgastos.app.core.Config
import com.misgastos.app.core.GoalParams
import com.misgastos.app.core.Debt
import com.misgastos.app.core.Fechas
import com.misgastos.app.core.Medio
import com.misgastos.app.core.MovType
import com.misgastos.app.core.Movement
import com.misgastos.app.core.ProjParams
import com.misgastos.app.core.Recurrence
import com.misgastos.app.core.Recurring
import com.misgastos.app.core.ThemeMode
import com.misgastos.app.widget.MisGastosWidget
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

/**
 * Único dueño de los datos. La app y el widget corren en el mismo proceso y leen
 * las mismas listas en memoria; cada cambio se guarda en un archivo JSON dentro del
 * almacenamiento privado de la app y refresca el widget. Sin servidor ni cuenta.
 */
object Repo {
    private const val FILE_NAME = "movimientos.json"

    private val lock = Any()
    private var file: File? = null
    private val movState = MutableStateFlow<List<Movement>>(emptyList())
    private val debtState = MutableStateFlow<List<Debt>>(emptyList())
    private val configState = MutableStateFlow(Config())
    private val recState = MutableStateFlow<List<Recurring>>(emptyList())
    private val io = Executors.newSingleThreadExecutor()

    val movements: StateFlow<List<Movement>> = movState.asStateFlow()
    val debts: StateFlow<List<Debt>> = debtState.asStateFlow()
    val config: StateFlow<Config> = configState.asStateFlow()
    val recurring: StateFlow<List<Recurring>> = recState.asStateFlow()

    /** Todos los datos juntos: es lo que se guarda en la copia de seguridad. */
    data class Snapshot(
        val movs: List<Movement>,
        val debts: List<Debt>,
        val config: Config,
        val recurring: List<Recurring>,
    )

    /** Carga los datos del disco la primera vez que se llama; después no hace nada. */
    fun init(context: Context) {
        synchronized(lock) {
            if (file != null) return
            val f = File(context.applicationContext.filesDir, FILE_NAME)
            read(f)
            file = f
        }
        DriveSync.load(context)
        applyDue(context)
    }

    // ---- movimientos ----

    fun upsert(context: Context, movement: Movement) {
        init(context)
        movState.update { it.upsertBy(movement) { m -> m.id } }
        persist(context)
    }

    fun remove(context: Context, id: String) {
        init(context)
        movState.update { list -> list.filterNot { it.id == id } }
        persist(context)
    }

    // ---- deudas ----

    fun upsertDebt(context: Context, debt: Debt) {
        init(context)
        debtState.update { it.upsertBy(debt) { d -> d.id } }
        persist(context)
    }

    fun removeDebt(context: Context, id: String) {
        init(context)
        debtState.update { list -> list.filterNot { it.id == id } }
        persist(context)
    }

    // ---- movimientos mensuales ----

    fun upsertRecurring(context: Context, r: Recurring) {
        init(context)
        recState.update { it.upsertBy(r) { x -> x.id } }
        persist(context)
        applyDue(context)
    }

    fun removeRecurring(context: Context, id: String) {
        init(context)
        recState.update { list -> list.filterNot { it.id == id } }
        persist(context)
    }

    /** Anota los movimientos mensuales que ya tocan. Se llama al abrir la app y al actualizar el widget. */
    fun applyDue(context: Context, today: LocalDate = LocalDate.now()) {
        synchronized(lock) {
            if (file == null) return
            val now = System.currentTimeMillis()
            val created = mutableListOf<Movement>()
            val updated = recState.value.map { r ->
                val months = Recurrence.dueMonths(r, today)
                if (months.isEmpty()) r
                else {
                    months.forEach { created += r.toMovement(it, now) }
                    r.copy(lastApplied = months.last())
                }
            }
            if (created.isEmpty()) return
            recState.value = updated
            movState.update { list ->
                val ids = list.mapTo(HashSet()) { it.id }
                list + created.filter { it.id !in ids }
            }
        }
        persist(context)
    }

    // ---- copia de seguridad ----

    fun snapshot(): Snapshot = Snapshot(movState.value, debtState.value, configState.value, recState.value)

    fun exportJson(): String = toJson(snapshot())

    /** Lee una copia de seguridad; null si el archivo no es una copia válida. */
    fun parseBackup(text: String): Snapshot? = runCatching {
        val root = JSONObject(text)
        if (!root.has("movs")) null else parse(root)
    }.getOrNull()

    /** Reemplaza todos los datos por los de [snap]. */
    fun restore(context: Context, snap: Snapshot) {
        init(context)
        synchronized(lock) {
            movState.value = snap.movs
            debtState.value = snap.debts
            configState.value = snap.config
            recState.value = snap.recurring
        }
        persist(context)
        applyDue(context)
    }

    // ---- configuración ----

    fun updateConfig(context: Context, change: (Config) -> Config) {
        init(context)
        val before = configState.value
        configState.update(change)
        if (configState.value != before) persist(context)
    }

    private fun <T> List<T>.upsertBy(item: T, id: (T) -> String): List<T> =
        if (any { id(it) == id(item) }) map { if (id(it) == id(item)) item else it } else this + item

    private fun persist(context: Context) {
        val app = context.applicationContext
        io.execute {
            val f = file ?: return@execute
            runCatching { write(f) }
            MisGastosWidget.refreshAll(app)
            DriveSync.schedule(app)
        }
    }

    // ---- archivo ----

    private fun read(f: File) {
        if (!f.exists()) return
        try {
            val snap = parse(JSONObject(f.readText()))
            movState.value = snap.movs
            debtState.value = snap.debts
            configState.value = snap.config
            recState.value = snap.recurring
        } catch (e: Exception) {
            // Archivo dañado: se guarda una copia antes de que un cambio nuevo lo pise.
            runCatching { f.copyTo(File(f.parentFile, "movimientos.dañado.json"), overwrite = true) }
        }
    }

    private fun <T> JSONArray?.mapObjects(parse: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                runCatching { parse(getJSONObject(i)) }.getOrNull()?.let(::add)
            }
        }
    }

    private fun parse(root: JSONObject) = Snapshot(
        movs = root.optJSONArray("movs").mapObjects(::movFromJson),
        debts = root.optJSONArray("debts").mapObjects(::debtFromJson),
        config = root.optJSONObject("cfg")?.let { runCatching { configFromJson(it) }.getOrNull() } ?: Config(),
        recurring = root.optJSONArray("rec").mapObjects(::recFromJson),
    )

    private fun toJson(s: Snapshot): String = JSONObject()
        .put("version", 3)
        .put("app", "mis-finanzas")
        .put("movs", JSONArray().apply { s.movs.forEach { put(movToJson(it)) } })
        .put("debts", JSONArray().apply { s.debts.forEach { put(debtToJson(it)) } })
        .put("cfg", configToJson(s.config))
        .put("rec", JSONArray().apply { s.recurring.forEach { put(recToJson(it)) } })
        .toString()

    private fun write(f: File) {
        val json = toJson(snapshot())
        val tmp = File(f.parentFile, "$FILE_NAME.tmp")
        tmp.writeText(json)
        Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    private fun movToJson(m: Movement) = JSONObject()
        .put("id", m.id)
        .put("t", if (m.type == MovType.IN) "in" else "out")
        .put("c", m.cents)
        .put("k", m.category.key)
        .put("d", m.date.toString())
        .put("n", m.note)
        .put("ts", m.ts)
        .put("m", m.medio.key)
        .apply { if (m.pix) put("px", true) }

    private fun movFromJson(o: JSONObject): Movement {
        val type = if (o.getString("t") == "in") MovType.IN else MovType.OUT
        return Movement(
            id = o.getString("id"),
            type = type,
            cents = o.getLong("c"),
            category = Category.fromKey(o.optString("k"), type),
            date = LocalDate.parse(o.getString("d")),
            note = o.optString("n"),
            ts = o.optLong("ts"),
            medio = Medio.fromKey(o.optString("m")),
            pix = o.optBoolean("px"),
        )
    }

    private fun debtToJson(d: Debt) = JSONObject()
        .put("id", d.id)
        .put("a", d.creditor)
        .put("s", d.balance)
        .put("q", d.installment)
        .put("dia", d.dueDay)
        .put("n", d.note)

    private fun debtFromJson(o: JSONObject) = Debt(
        id = o.getString("id"),
        creditor = o.getString("a"),
        balance = o.optLong("s"),
        installment = o.optLong("q"),
        dueDay = o.optInt("dia"),
        note = o.optString("n"),
    )

    private fun recToJson(r: Recurring) = JSONObject()
        .put("id", r.id)
        .put("t", if (r.type == MovType.IN) "in" else "out")
        .put("c", r.cents)
        .put("k", r.category.key)
        .put("n", r.note)
        .put("m", r.medio.key)
        .put("day", r.day)
        .put("start", Fechas.monthInput(r.startMonth))
        .put("last", r.lastApplied?.let(Fechas::monthInput) ?: "")
        .apply { if (r.pix) put("px", true) }

    private fun recFromJson(o: JSONObject): Recurring {
        val type = if (o.getString("t") == "in") MovType.IN else MovType.OUT
        return Recurring(
            id = o.getString("id"),
            type = type,
            cents = o.getLong("c"),
            category = Category.fromKey(o.optString("k"), type),
            note = o.optString("n"),
            medio = Medio.fromKey(o.optString("m")),
            day = o.optInt("day", 1).coerceIn(1, 31),
            startMonth = Fechas.parseMonth(o.getString("start")) ?: error("mes inválido"),
            lastApplied = Fechas.parseMonth(o.optString("last")),
            pix = o.optBoolean("px"),
        )
    }

    private fun configToJson(c: Config): JSONObject {
        val budgets = JSONObject()
        c.budgets.forEach { (k, v) -> budgets.put(k, v) }
        val p = c.proj
        val proj = JSONObject()
            .put("inc", p.income)
            .put("seg", p.benefit)
            .put("until", p.benefitUntil?.let(Fechas::monthInput) ?: "")
            .put("spend", p.spend)
            .put("start", p.start)
        val bal = JSONObject()
        c.balances.forEach { (k, b) -> bal.put(k, JSONObject().put("c", b.cents).put("ts", b.ts)) }
        val goal = JSONObject().put("days", c.goal.workDays).put("extra", c.goal.extraPct)
        return JSONObject().put("medio", c.medio.key).put("budgets", budgets).put("proj", proj).put("lastBackup", c.lastBackup).put("theme", c.theme.key)
            .put("bal", bal).put("goal", goal)
    }

    private fun configFromJson(o: JSONObject): Config {
        val budgets = mutableMapOf<String, Long>()
        o.optJSONObject("budgets")?.let { b ->
            b.keys().forEach { k -> b.optLong(k).takeIf { it > 0 }?.let { budgets[k] = it } }
        }
        val def = ProjParams()
        val p = o.optJSONObject("proj")
        val proj = if (p == null) def else ProjParams(
            income = p.optLong("inc", def.income),
            benefit = p.optLong("seg", def.benefit),
            benefitUntil = Fechas.parseMonth(p.optString("until")),
            spend = p.optLong("spend", def.spend),
            start = p.optLong("start", def.start),
        )
        return Config(
            medio = Medio.fromKey(o.optString("medio")),
            budgets = budgets,
            proj = proj,
            lastBackup = o.optLong("lastBackup", 0L),
            theme = ThemeMode.fromKey(o.optString("theme")),
            balances = buildMap {
                o.optJSONObject("bal")?.let { b ->
                    b.keys().forEach { k -> b.optJSONObject(k)?.let { put(k, BalanceBase(it.optLong("c"), it.optLong("ts"))) } }
                }
            },
            goal = o.optJSONObject("goal")?.let {
                GoalParams(workDays = it.optInt("days", 6).coerceIn(1, 7), extraPct = it.optInt("extra", 20).coerceIn(0, 200))
            } ?: GoalParams(),
        )
    }
}
