package kinox.orbitcash.data.entity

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
 * INGRESO y GASTO cambian el dinero diario. Los otros dos solo cambian el saldo de una meta:
 * GASTO_META es dinero que se gastó directamente de ella (ya se descontó del diario al aportarlo) y
 * YA_AHORRADO es dinero que se tenía guardado aparte y nunca pasó por el diario.
 */
enum class TipoMovimiento { INGRESO, GASTO, GASTO_META, YA_AHORRADO }

@Entity(tableName = "categorias")
data class Categoria(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val tipo: TipoMovimiento,
    val icono: String? = null          // clave de BibliotecaIconos; null en las precargadas
)

/**
 * Una compra o un préstamo que se paga en cuotas iguales cada mes. Cuántas van pagadas no se guarda:
 * son [pagadasAntes] más los movimientos enlazados (ver DeudaEnCuotas).
 */
@Entity(tableName = "deudas")
data class Deuda(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,                // ej. "Televisor"
    val cuotaCentavos: Long,           // lo que se paga cada mes
    val meses: Int,                    // cuántas cuotas son en total
    val pagadasAntes: Int = 0,         // las que ya se habían pagado al anotarla
    val diaPago: Int,                  // 1..31
    val inicio: Long,                  // epochDay del primer vencimiento que se paga desde la app
    val activa: Boolean = true         // false si se ocultó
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
    val deudaId: Long? = null,         // si el gasto es la cuota de una deuda
    val obligacionId: Long? = null,    // si el gasto paga una obligación fija
    /*
     * Movimiento de una meta: GASTO = aporte, INGRESO = retiro al dinero diario,
     * GASTO_META = dinero gastado desde la meta, YA_AHORRADO = dinero que ya se tenía aparte.
     */
    val metaId: Long? = null,
    val venceEl: Long? = null          // si paga una obligación: el vencimiento que cubre
) {
    /** true si sube el saldo de su meta; false si lo baja. */
    val sumaALaMeta: Boolean get() = tipo == TipoMovimiento.GASTO || tipo == TipoMovimiento.YA_AHORRADO
}

/** Meta de ahorro. Sin objetivo es una meta "sin límite". Su saldo se calcula con sus movimientos. */
@Entity(tableName = "metas")
data class Meta(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val objetivoCentavos: Long?,
    val icono: String                  // clave de BibliotecaIconos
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
    val diaVencimiento: Int,           // día del mes, 1..31
    val categoriaId: Long?,
    val activa: Boolean = true,
    val desde: Long                    // epochDay: lo que vencía antes no se cuenta como atrasado
)

/** Resultado de un JOIN: el movimiento junto con el nombre y el ícono de su categoría. */
data class MovimientoConCategoria(
    @Embedded val movimiento: Movimiento,
    val categoriaNombre: String?,
    val categoriaIcono: String? = null,
    val metaNombre: String? = null,
    val metaIcono: String? = null
)
