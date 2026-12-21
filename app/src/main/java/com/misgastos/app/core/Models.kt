package com.misgastos.app.core

import java.time.LocalDate
import java.time.YearMonth

enum class MovType { IN, OUT }

/**
 * Categorías. Las claves (key) son estables: se guardan en el archivo de datos.
 * [countsAsExpense] = false: no suma en "Salió" (pagar la factura de la tarjeta, cuyas compras ya se contaron).
 */
enum class Category(
    val key: String,
    val label: String,
    val type: MovType,
    val countsAsExpense: Boolean = true,
    val countsAsIncome: Boolean = true,
) {
    ALQUILER("alquiler", "Alquiler", MovType.OUT),
    SUPERMERCADO("mercado", "Supermercado", MovType.OUT),
    TRANSPORTE("transporte", "Transporte", MovType.OUT),
    EDUCACION("educacion", "Educación", MovType.OUT),
    SALUD("salud", "Salud y farmacia", MovType.OUT),
    SERVICIOS("servicios", "Servicios", MovType.OUT),
    COMPRAS("compras", "Compras", MovType.OUT),
    SUSCRIPCIONES("suscripciones", "Suscripciones", MovType.OUT),
    DEUDAS("deudas", "Pago de deudas", MovType.OUT),
    PAGO_TARJETA("pago_tarjeta", "Pago de tarjeta", MovType.OUT, countsAsExpense = false),
    OTROS("otros", "Otros gastos", MovType.OUT),

    TRABAJO("trabajo", "Trabajo", MovType.IN),
    SEGURO("seguro", "Seguro de desempleo", MovType.IN),
    OTROS_IN("otros_in", "Otros ingresos", MovType.IN),

    /** Pasar plata entre tus cuentas (sacar efectivo, depositar): no es gasto ni ingreso. */
    MOVER_SALE("mover_sale", "Entre mis cuentas", MovType.OUT, countsAsExpense = false),
    MOVER_ENTRA("mover_entra", "Entre mis cuentas", MovType.IN, countsAsIncome = false);

    val isTransfer: Boolean get() = this == MOVER_SALE || this == MOVER_ENTRA

    companion object {
        fun forType(type: MovType): List<Category> = entries.filter { it.type == type && !it.isTransfer }

        fun default(type: MovType): Category = if (type == MovType.IN) OTROS_IN else OTROS

        fun fromKey(key: String?, type: MovType): Category =
            entries.firstOrNull { it.key == key && it.type == type } ?: default(type)
    }
}

/** Medio de pago. */
enum class Medio(val key: String, val label: String, val isCredit: Boolean = false) {
    EFECTIVO("efectivo", "Efectivo"),
    NUBANK("nubank", "Nubank débito"),
    NUBANK_CREDITO("nubank_credito", "Nubank crédito", isCredit = true),
    PAGBANK("pagbank", "PagBank");

    companion object {
        fun fromKey(key: String?): Medio = entries.firstOrNull { it.key == key } ?: EFECTIVO
    }
}

/** Un movimiento. El monto se guarda en centavos (siempre positivo); el signo lo da [type]. */
data class Movement(
    val id: String,
    val type: MovType,
    val cents: Long,
    val category: Category,
    val date: LocalDate,
    val note: String,
    val ts: Long,
    val medio: Medio = Medio.EFECTIVO,
    /** Se pagó o recibió por Pix (desde la cuenta de [medio]). */
    val pix: Boolean = false,
) {
    /** "Nubank débito · Pix" o solo el medio. */
    val medioLabel: String get() = Pix.label(medio, pix)

    /** Nombre a mostrar: la nota o, si está vacía, la categoría. */
    val title: String get() = note.ifBlank { category.label }

    /** "− R$ 45" para una salida, "+ R$ 100" para una entrada. */
    val signedAmount: String get() = (if (type == MovType.IN) "+ " else "− ") + Money.format(cents)

    /** Creado automáticamente por un movimiento mensual. */
    val isFromRecurring: Boolean get() = id.startsWith(Recurring.ID_PREFIX)
}

/** Pix: no es un medio aparte, sale o entra por una cuenta (Nubank, PagBank). */
object Pix {
    fun label(medio: Medio, pix: Boolean): String = if (pix) "${medio.label} · Pix" else medio.label

    /** El efectivo no hace Pix: se pasa a Nubank débito. */
    fun medioFor(medio: Medio): Medio = if (medio == Medio.EFECTIVO) Medio.NUBANK else medio
}

/** Salida que cuenta como gasto (no es un pago de factura ni un paso entre cuentas). */
val Movement.isExpense: Boolean get() = type == MovType.OUT && category.countsAsExpense

/** Entrada que cuenta como ingreso (no es plata que pasó de una cuenta tuya a otra). */
val Movement.isIncome: Boolean get() = type == MovType.IN && category.countsAsIncome

object Totals {
    fun income(list: List<Movement>): Long = list.filter { it.isIncome }.sumOf { it.cents }
    fun expense(list: List<Movement>): Long = list.filter { it.isExpense }.sumOf { it.cents }
    fun balance(list: List<Movement>): Long = income(list) - expense(list)
}

/** Una deuda: cuánto se debe, cuota mensual y día de vencimiento (0 = sin día). */
data class Debt(
    val id: String,
    val creditor: String,
    val balance: Long,
    val installment: Long,
    val dueDay: Int,
    val note: String,
)

/** Valores de la proyección a 12 meses (en centavos). Los iniciales son los de tu planilla de diciembre. */
data class ProjParams(
    val income: Long = 260_000,
    val benefit: Long = 196_600,
    val benefitUntil: YearMonth? = YearMonth.of(2027, 3),
    val spend: Long = 533_000,
    val start: Long = 0,
)

/** Configuración: presupuesto por categoría (clave de categoría -> centavos), medio por defecto y proyección. */
data class Config(
    val medio: Medio = Medio.EFECTIVO,
    val budgets: Map<String, Long> = emptyMap(),
    val proj: ProjParams = ProjParams(),
    /** Momento de la última copia de seguridad (epoch ms), 0 = nunca. */
    val lastBackup: Long = 0,
    val theme: ThemeMode = ThemeMode.DARK,
    /** Saldo real de cada cuenta (clave del medio) en un momento; lo anotado después se suma o resta. */
    val balances: Map<String, BalanceBase> = emptyMap(),
    val goal: GoalParams = GoalParams(),
)

/** Saldo real de una cuenta en el momento [ts] (epoch ms). */
data class BalanceBase(val cents: Long, val ts: Long)

/** Meta diaria: días que trabajas por semana (lunes a ...) y % extra para colchón o inversión. */
data class GoalParams(val workDays: Int = 6, val extraPct: Int = 20)

/** Apariencia: oscuro, claro o según el ajuste del teléfono. */
enum class ThemeMode(val key: String, val label: String) {
    DARK("dark", "Oscuro"),
    LIGHT("light", "Claro"),
    SYSTEM("system", "Automático");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: DARK
    }
}

/**
 * Movimiento que se repite cada mes el día [day] (si el mes es más corto, el último día).
 * [lastApplied] es el último mes ya anotado.
 */
data class Recurring(
    val id: String,
    val type: MovType,
    val cents: Long,
    val category: Category,
    val note: String,
    val medio: Medio,
    val day: Int,
    val startMonth: YearMonth,
    val lastApplied: YearMonth?,
    val pix: Boolean = false,
) {
    val title: String get() = note.ifBlank { category.label }
    val signedAmount: String get() = (if (type == MovType.IN) "+ " else "− ") + Money.format(cents)

    fun dueDate(month: YearMonth): LocalDate = month.atDay(minOf(day, month.lengthOfMonth()))

    /** El movimiento de [month]. El id fijo evita anotarlo dos veces. */
    fun toMovement(month: YearMonth, now: Long): Movement = Movement(
        id = "$ID_PREFIX$id-$month",
        type = type,
        cents = cents,
        category = category,
        date = dueDate(month),
        note = note,
        ts = now,
        medio = medio,
        pix = pix,
    )

    companion object {
        const val ID_PREFIX = "rec-"
    }
}
