package com.misgastos.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Copia automática a Google Drive (o a cualquier carpeta que ofrezca el selector de archivos).
 * La persona elige una vez dónde crear el archivo; Android da permiso permanente para escribir
 * en él. Después de cada cambio (con unos segundos de espera para agrupar varios) se reescribe
 * el archivo con todos los datos, en el mismo formato que la copia de seguridad.
 * Está apagada hasta que se activa en Ajustes. El estado vive aparte de los datos (no viaja en
 * las copias) para que escribir el estado no provoque otra sincronización.
 */
object DriveSync {
    const val FILE_NAME = "mis-finanzas-datos.json"
    private const val PREFS = "drive_sync"
    private const val DELAY_MS = 4_000L

    data class Status(val uri: String? = null, val lastOk: Long = 0L, val error: Boolean = false) {
        val enabled: Boolean get() = uri != null
    }

    private val state = MutableStateFlow(Status())
    val status: StateFlow<Status> = state.asStateFlow()

    private val exec = Executors.newSingleThreadScheduledExecutor()
    private var pending: ScheduledFuture<*>? = null
    private var loaded = false

    fun load(context: Context) {
        synchronized(this) {
            if (loaded) return
            val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            state.value = Status(p.getString("uri", null), p.getLong("lastOk", 0L), p.getBoolean("error", false))
            loaded = true
        }
    }

    /** Guarda el archivo elegido con el selector y hace la primera copia enseguida. */
    fun enable(context: Context, uri: Uri) {
        load(context)
        val app = context.applicationContext
        runCatching {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        save(app, Status(uri.toString(), 0L, false))
        schedule(app, 0L)
    }

    fun disable(context: Context) {
        load(context)
        val app = context.applicationContext
        state.value.uri?.let { u ->
            runCatching {
                app.contentResolver.releasePersistableUriPermission(
                    Uri.parse(u),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
        }
        synchronized(this) { pending?.cancel(false) }
        save(app, Status())
    }

    /** Pide una copia; si llegan varios cambios seguidos, se escribe una sola vez. */
    fun schedule(context: Context, delayMs: Long = DELAY_MS) {
        load(context)
        if (!state.value.enabled) return
        val app = context.applicationContext
        synchronized(this) {
            pending?.cancel(false)
            pending = exec.schedule({ write(app) }, delayMs, TimeUnit.MILLISECONDS)
        }
    }

    private fun write(app: Context) {
        val u = state.value.uri ?: return
        val bytes = Repo.exportJson().toByteArray(Charsets.UTF_8)
        val ok = runCatching {
            val uri = Uri.parse(u)
            val out = runCatching { app.contentResolver.openOutputStream(uri, "wt") }.getOrNull()
                ?: app.contentResolver.openOutputStream(uri, "w")
                ?: error("sin salida")
            out.use { it.write(bytes) }
        }.isSuccess
        val cur = state.value
        if (cur.uri != u) return // la desactivaron mientras escribía
        save(app, if (ok) cur.copy(lastOk = System.currentTimeMillis(), error = false) else cur.copy(error = true))
    }

    private fun save(app: Context, s: Status) {
        state.value = s
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("uri", s.uri)
            .putLong("lastOk", s.lastOk)
            .putBoolean("error", s.error)
            .apply()
    }
}
