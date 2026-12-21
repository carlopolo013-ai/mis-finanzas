package com.misgastos.app.core

import java.time.LocalDate
import java.time.YearMonth

enum class MovType { IN, OUT }

/** Categorías. Las claves (key) son estables: se guardan en el archivo de datos. */
enum class Category(val key: String, val label: String, val type: MovType) {
    ALQUILER("alquiler", "Alquiler", MovType.OUT),
    SUPERMERCADO("mercado", "Supermercado", MovType.OUT),
    TRANSPORTE("transporte", "Transporte", MovType.OUT),
    EDUCACION("educacion", "Educación", MovType.OUT),
    SALUD("salud", "Salud y farmacia", MovType.OUT),
    SERVICIOS("servicios", "Servicios", MovType.OUT),
    COMPRAS("compras", "Compras", MovType.OUT),
    SUSCRIPCIONES("suscripciones", "Suscripciones", MovType.OUT),
    DEUDAS("deudas", "Pago de deudas", MovType.OUT),
    OTROS("otros", "Otros gastos", MovType.OUT),

    TRABAJO("trabajo", "Trabajo", MovType.IN),
    SEGURO("seguro", "Seguro de desempleo", MovType.IN),
    OTROS_IN("otros_in", "Otros ingresos", MovType.IN);

    companion object {
        fun forType(type: MovType): List<Category> = entries.filter { it.type == type }

        fun default(type: MovType): Category = if (type == MovType.IN) OTROS_IN else OTROS

        fun fromKey(key: String?, type: MovType): Category =
            entries.firstOrNull { it.key == key && it.type == type } ?: default(type)
    }
}

/** Medio de pago. */
enum class Medio(val key: String, val label: String) {
    EFECTIVO("efectivo", "Efectivo"),
    NUBANK("nubank", "Nubank"),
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
) {
    /** Nombre a mostrar: la nota o, si está vacía, la categoría. */
    val title: String get() = note.ifBlank { category.label }

    /** "− R$ 45" para una salida, "+ R$ 100" para una entrada. */
    val signedAmount: String get() = (if (type == MovType.IN) "+ " else "− ") + Money.format(cents)
}

object Totals {
    fun income(list: List<Movement>): Long = list.filter { it.type == MovType.IN }.sumOf { it.cents }
    fun expense(list: List<Movement>): Long = list.filter { it.type == MovType.OUT }.sumOf { it.cents }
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
)
