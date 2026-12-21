package com.misgastos.app.data

import android.content.Context
import com.misgastos.app.core.Category
import com.misgastos.app.core.Config
import com.misgastos.app.core.Debt
import com.misgastos.app.core.Fechas
import com.misgastos.app.core.Medio
import com.misgastos.app.core.MovType
import com.misgastos.app.core.Movement
import com.misgastos.app.core.ProjParams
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
    private val io = Executors.newSingleThreadExecutor()

    val movements: StateFlow<List<Movement>> = movState.asStateFlow()
    val debts: StateFlow<List<Debt>> = debtState.asStateFlow()
    val config: StateFlow<Config> = configState.asStateFlow()

    /** Carga los datos del disco la primera vez que se llama; después no hace nada. */
    fun init(context: Context) {
        synchronized(lock) {
            if (file != null) return
            val f = File(context.applicationContext.filesDir, FILE_NAME)
            read(f)
            file = f
        }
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
        }
    }

    // ---- archivo ----

    private fun read(f: File) {
        if (!f.exists()) return
        try {
            val root = JSONObject(f.readText())
            movState.value = root.optJSONArray("movs").mapObjects(::movFromJson)
            debtState.value = root.optJSONArray("debts").mapObjects(::debtFromJson)
            configState.value = root.optJSONObject("cfg")?.let { runCatching { configFromJson(it) }.getOrNull() } ?: Config()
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

    private fun write(f: File) {
        val movs = JSONArray().apply { movState.value.forEach { put(movToJson(it)) } }
        val debts = JSONArray().apply { debtState.value.forEach { put(debtToJson(it)) } }
        val json = JSONObject()
            .put("version", 2)
            .put("movs", movs)
            .put("debts", debts)
            .put("cfg", configToJson(configState.value))
            .toString()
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
        return JSONObject().put("medio", c.medio.key).put("budgets", budgets).put("proj", proj)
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
        return Config(medio = Medio.fromKey(o.optString("medio")), budgets = budgets, proj = proj)
    }
}
