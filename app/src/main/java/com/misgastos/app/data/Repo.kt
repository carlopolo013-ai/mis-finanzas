package com.misgastos.app.data

import android.content.Context
import com.misgastos.app.core.Category
import com.misgastos.app.core.MovType
import com.misgastos.app.core.Movement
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
 * la misma lista en memoria; cada cambio se guarda en un archivo JSON dentro del
 * almacenamiento privado de la app y refresca el widget. Sin servidor ni cuenta.
 */
object Repo {
    private const val FILE_NAME = "movimientos.json"

    private val lock = Any()
    private var file: File? = null
    private val state = MutableStateFlow<List<Movement>>(emptyList())
    private val io = Executors.newSingleThreadExecutor()

    val movements: StateFlow<List<Movement>> = state.asStateFlow()

    /** Carga los datos del disco la primera vez que se llama; después no hace nada. */
    fun init(context: Context) {
        synchronized(lock) {
            if (file != null) return
            val f = File(context.applicationContext.filesDir, FILE_NAME)
            state.value = read(f)
            file = f
        }
    }

    fun upsert(context: Context, movement: Movement) {
        init(context)
        state.update { list ->
            if (list.any { it.id == movement.id }) list.map { if (it.id == movement.id) movement else it }
            else list + movement
        }
        persist(context)
    }

    fun remove(context: Context, id: String) {
        init(context)
        state.update { list -> list.filterNot { it.id == id } }
        persist(context)
    }

    private fun persist(context: Context) {
        val app = context.applicationContext
        io.execute {
            val f = file ?: return@execute
            runCatching { write(f, state.value) }
            MisGastosWidget.refreshAll(app)
        }
    }

    // ---- archivo ----

    private fun read(f: File): List<Movement> {
        if (!f.exists()) return emptyList()
        return try {
            val arr = JSONObject(f.readText()).getJSONArray("movs")
            buildList {
                for (i in 0 until arr.length()) {
                    runCatching { fromJson(arr.getJSONObject(i)) }.getOrNull()?.let(::add)
                }
            }
        } catch (e: Exception) {
            // Archivo dañado: se guarda una copia antes de que un cambio nuevo lo pise.
            runCatching { f.copyTo(File(f.parentFile, "movimientos.dañado.json"), overwrite = true) }
            emptyList()
        }
    }

    private fun write(f: File, list: List<Movement>) {
        val arr = JSONArray()
        list.forEach { arr.put(toJson(it)) }
        val json = JSONObject().put("version", 1).put("movs", arr).toString()
        val tmp = File(f.parentFile, "$FILE_NAME.tmp")
        tmp.writeText(json)
        Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    private fun toJson(m: Movement) = JSONObject()
        .put("id", m.id)
        .put("t", if (m.type == MovType.IN) "in" else "out")
        .put("c", m.cents)
        .put("k", m.category.key)
        .put("d", m.date.toString())
        .put("n", m.note)
        .put("ts", m.ts)

    private fun fromJson(o: JSONObject): Movement {
        val type = if (o.getString("t") == "in") MovType.IN else MovType.OUT
        return Movement(
            id = o.getString("id"),
            type = type,
            cents = o.getLong("c"),
            category = Category.fromKey(o.optString("k"), type),
            date = LocalDate.parse(o.getString("d")),
            note = o.optString("n"),
            ts = o.optLong("ts"),
        )
    }
}
