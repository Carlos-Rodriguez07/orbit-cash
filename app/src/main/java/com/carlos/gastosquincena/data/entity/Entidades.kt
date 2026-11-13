package com.carlos.gastosquincena.data.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Todos los montos se guardan en CENTAVOS (Long) para evitar errores
 * de redondeo de Double. $12.50 -> 1250.
 * Las fechas se guardan como epochDay (días desde 1970-01-01), que se
 * obtienen con LocalDate.toEpochDay() y facilitan las consultas por rango.
 */

/**
 * GASTO_META es dinero que se gastó directamente de una meta: ya se descontó del disponible al
 * aportarlo, así que solo se anota y no entra en los totales de la quincena.
 */
enum class TipoMovimiento { INGRESO, GASTO, GASTO_META }

enum class Frecuencia { MENSUAL, QUINCENAL }

@Entity(tableName = "categorias")
data class Categoria(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val tipo: TipoMovimiento,
    val icono: String? = null          // clave de BibliotecaIconos; null en las precargadas
)

@Entity(tableName = "deudas")
data class Deuda(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,                // ej. "Tarjeta BAC"
    val saldoCentavos: Long,
    val tasaAnual: Double,             // porcentaje, ej. 24.0
    val pagoMinimoCentavos: Long,
    val diaPago: Int,                  // 1..31
    val diaCorte: Int? = null,         // solo tarjetas de crédito
    val activa: Boolean = true
)

@Entity(
    tableName = "movimientos",
    foreignKeys = [
        ForeignKey(
            entity = Categoria::class,
            parentColumns = ["id"],
            childColumns = ["categoriaId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = Deuda::class,
            parentColumns = ["id"],
            childColumns = ["deudaId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = Obligacion::class,
            parentColumns = ["id"],
            childColumns = ["obligacionId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = Meta::class,
            parentColumns = ["id"],
            childColumns = ["metaId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("categoriaId"), Index("deudaId"), Index("obligacionId"), Index("fecha"), Index("metaId")
    ]
)
data class Movimiento(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tipo: TipoMovimiento,
    val montoCentavos: Long,
    val descripcion: String,
    val fecha: Long,                   // epochDay
    val categoriaId: Long?,
    val deudaId: Long? = null,         // si el gasto es un pago a una deuda
    val obligacionId: Long? = null,    // si el gasto paga una obligación fija
    /*
     * Movimiento de una meta: GASTO = aporte, INGRESO = retiro al disponible,
     * GASTO_META = dinero gastado desde la meta.
     */
    val metaId: Long? = null
)

/** Meta de ahorro. Sin objetivo es una meta "sin límite". Su saldo se calcula con sus movimientos. */
@Entity(tableName = "metas")
data class Meta(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val objetivoCentavos: Long?,
    val icono: String                  // clave de BibliotecaIconos
)

/** Inicio adelantado a mano de una quincena (cuando el pago llega antes). [inicio] es epochDay. */
@Entity(tableName = "adelantos_quincena", primaryKeys = ["anio", "mes", "numero"])
data class AdelantoQuincena(
    val anio: Int,
    val mes: Int,
    val numero: Int,
    val inicio: Long
)

/** Total gastado por categoría en un rango. Los aportes a metas van aparte (esAhorro). */
data class GastoPorCategoria(
    val nombre: String?,
    val icono: String?,
    val esAhorro: Boolean,
    val totalCentavos: Long
)

data class MetaConSaldo(
    @Embedded val meta: Meta,
    val saldoCentavos: Long
)

@Entity(
    tableName = "obligaciones",
    foreignKeys = [
        ForeignKey(
            entity = Categoria::class,
            parentColumns = ["id"],
            childColumns = ["categoriaId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("categoriaId")]
)
data class Obligacion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,                // ej. "Internet", "Cuota universidad"
    val montoCentavos: Long,
    /*
     * MENSUAL: día del mes en que vence (1..31).
     * QUINCENAL: día de la 1.ª quincena (1..15); en la 2.ª vence ese día + 15.
     */
    val diaVencimiento: Int,
    val frecuencia: Frecuencia,
    val categoriaId: Long?,
    val activa: Boolean = true
)

/** Resultado de un JOIN: el movimiento junto con el nombre y el ícono de su categoría. */
data class MovimientoConCategoria(
    @Embedded val movimiento: Movimiento,
    val categoriaNombre: String?,
    val categoriaIcono: String? = null,
    val metaNombre: String? = null,
    val metaIcono: String? = null
)
