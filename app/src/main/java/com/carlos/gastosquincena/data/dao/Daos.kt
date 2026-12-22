package com.carlos.gastosquincena.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.carlos.gastosquincena.data.entity.AdelantoQuincena
import com.carlos.gastosquincena.data.entity.Categoria
import com.carlos.gastosquincena.data.entity.Deuda
import com.carlos.gastosquincena.data.entity.GastoPorCategoria
import com.carlos.gastosquincena.data.entity.Meta
import com.carlos.gastosquincena.data.entity.MetaConSaldo
import com.carlos.gastosquincena.data.entity.Movimiento
import com.carlos.gastosquincena.data.entity.MovimientoConCategoria
import com.carlos.gastosquincena.data.entity.Obligacion
import com.carlos.gastosquincena.data.entity.TipoMovimiento
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoriaDao {
    @Query("SELECT * FROM categorias WHERE tipo = :tipo ORDER BY nombre")
    fun observarPorTipo(tipo: TipoMovimiento): Flow<List<Categoria>>

    /** Primero las que más se han usado a mano desde [desde]; los pagos no cuentan. */
    @Query(
        """
        SELECT c.* FROM categorias c
        LEFT JOIN movimientos m ON m.categoriaId = c.id AND m.fecha >= :desde
            AND m.deudaId IS NULL AND m.obligacionId IS NULL
        WHERE c.tipo = :tipo
        GROUP BY c.id
        ORDER BY COUNT(m.id) DESC, c.nombre
        """
    )
    fun observarPorUso(tipo: TipoMovimiento, desde: Long): Flow<List<Categoria>>

    @Query("SELECT * FROM categorias WHERE id = :id")
    suspend fun obtener(id: Long): Categoria?

    @Query("SELECT * FROM categorias WHERE nombre = :nombre LIMIT 1")
    suspend fun buscarPorNombre(nombre: String): Categoria?

    @Insert
    suspend fun insertar(categoria: Categoria): Long
}

@Dao
interface MovimientoDao {
    @Insert
    suspend fun insertar(movimiento: Movimiento): Long

    @Update
    suspend fun actualizar(movimiento: Movimiento)

    @Delete
    suspend fun eliminar(movimiento: Movimiento)

    /** true si el usuario ya ha guardado algo, sea lo que sea. */
    @Query(
        """
        SELECT EXISTS(SELECT 1 FROM movimientos) OR EXISTS(SELECT 1 FROM deudas)
            OR EXISTS(SELECT 1 FROM obligaciones) OR EXISTS(SELECT 1 FROM metas)
        """
    )
    suspend fun hayDatos(): Boolean

    @Query("SELECT * FROM movimientos WHERE id = :id")
    suspend fun obtener(id: Long): Movimiento?

    @Query(
        """
        SELECT m.*, c.nombre AS categoriaNombre, c.icono AS categoriaIcono,
               mt.nombre AS metaNombre, mt.icono AS metaIcono
        FROM movimientos m
        LEFT JOIN categorias c ON c.id = m.categoriaId
        LEFT JOIN metas mt ON mt.id = m.metaId
        WHERE m.fecha BETWEEN :desde AND :hasta
        ORDER BY m.fecha DESC, m.id DESC
        """
    )
    fun observarEnRango(desde: Long, hasta: Long): Flow<List<MovimientoConCategoria>>

    /** Toda la actividad, de la más reciente a la más antigua, para exportarla. */
    @Query(
        """
        SELECT m.*, c.nombre AS categoriaNombre, c.icono AS categoriaIcono,
               mt.nombre AS metaNombre, mt.icono AS metaIcono
        FROM movimientos m
        LEFT JOIN categorias c ON c.id = m.categoriaId
        LEFT JOIN metas mt ON mt.id = m.metaId
        ORDER BY m.fecha DESC, m.id DESC
        """
    )
    suspend fun obtenerTodos(): List<MovimientoConCategoria>

    @Query(
        """
        SELECT COALESCE(SUM(montoCentavos), 0) FROM movimientos
        WHERE tipo = :tipo AND fecha BETWEEN :desde AND :hasta
        """
    )
    fun observarTotal(tipo: TipoMovimiento, desde: Long, hasta: Long): Flow<Long>

    /** El id de la deuda por cada pago registrado en el rango: se repite si se pagó más de una vez. */
    @Query(
        """
        SELECT deudaId FROM movimientos
        WHERE deudaId IS NOT NULL AND fecha BETWEEN :desde AND :hasta
        """
    )
    fun observarDeudasPagadas(desde: Long, hasta: Long): Flow<List<Long>>

    @Query("SELECT * FROM movimientos WHERE obligacionId = :id AND fecha BETWEEN :desde AND :hasta ORDER BY fecha, id")
    suspend fun pagosDeObligacion(id: Long, desde: Long, hasta: Long): List<Movimiento>

    @Query("SELECT * FROM movimientos WHERE deudaId = :id AND fecha BETWEEN :desde AND :hasta ORDER BY fecha, id")
    suspend fun pagosDeDeuda(id: Long, desde: Long, hasta: Long): List<Movimiento>

    /** Gastos del rango agrupados por categoría, del mayor al menor. GASTO_META no cuenta. */
    @Query(
        """
        SELECT c.nombre AS nombre, c.icono AS icono, (m.metaId IS NOT NULL) AS esAhorro,
               SUM(m.montoCentavos) AS totalCentavos
        FROM movimientos m
        LEFT JOIN categorias c ON c.id = m.categoriaId
        WHERE m.tipo = 'GASTO' AND m.fecha BETWEEN :desde AND :hasta
        GROUP BY m.categoriaId, esAhorro
        ORDER BY totalCentavos DESC
        """
    )
    fun observarGastosPorCategoria(desde: Long, hasta: Long): Flow<List<GastoPorCategoria>>

    /** El id de la obligación por cada pago registrado en el rango: se repite si se pagó más de una vez. */
    @Query(
        """
        SELECT obligacionId FROM movimientos
        WHERE obligacionId IS NOT NULL AND fecha BETWEEN :desde AND :hasta
        """
    )
    fun observarObligacionesPagadas(desde: Long, hasta: Long): Flow<List<Long>>
}

/** Un aporte suma al saldo; un retiro o un gasto desde la meta restan. */
private const val SALDO_META = """
    COALESCE(SUM(CASE
        WHEN m.tipo = 'GASTO' THEN m.montoCentavos
        WHEN m.tipo IN ('INGRESO', 'GASTO_META') THEN -m.montoCentavos
        ELSE 0 END), 0)
"""

@Dao
interface MetaDao {
    @Insert
    suspend fun insertar(meta: Meta): Long

    @Update
    suspend fun actualizar(meta: Meta)

    @Delete
    suspend fun eliminar(meta: Meta)

    @Query("SELECT * FROM metas WHERE id = :id")
    suspend fun obtener(id: Long): Meta?

    @Query(
        "SELECT mt.*, $SALDO_META AS saldoCentavos FROM metas mt " +
            "LEFT JOIN movimientos m ON m.metaId = mt.id GROUP BY mt.id ORDER BY mt.nombre"
    )
    fun observarConSaldo(): Flow<List<MetaConSaldo>>

    @Query("SELECT $SALDO_META FROM movimientos m WHERE m.metaId = :id")
    suspend fun saldo(id: Long): Long
}

@Dao
interface AdelantoQuincenaDao {
    @Query("SELECT * FROM adelantos_quincena")
    fun observarTodos(): Flow<List<AdelantoQuincena>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(adelanto: AdelantoQuincena)

    @Query("DELETE FROM adelantos_quincena WHERE anio = :anio AND mes = :mes AND numero = :numero")
    suspend fun eliminar(anio: Int, mes: Int, numero: Int)
}

@Dao
interface DeudaDao {
    @Insert
    suspend fun insertar(deuda: Deuda): Long

    @Update
    suspend fun actualizar(deuda: Deuda)

    @Delete
    suspend fun eliminar(deuda: Deuda)

    @Query("SELECT * FROM deudas WHERE activa = 1 ORDER BY diaPago")
    fun observarActivas(): Flow<List<Deuda>>

    @Query("SELECT * FROM deudas WHERE activa = 0 ORDER BY nombre")
    fun observarInactivas(): Flow<List<Deuda>>

    @Query("UPDATE deudas SET activa = :activa WHERE id = :id")
    suspend fun cambiarActiva(id: Long, activa: Boolean)

    @Query("UPDATE deudas SET activa = 1, saldoCentavos = :saldoCentavos WHERE id = :id")
    suspend fun reactivarConSaldo(id: Long, saldoCentavos: Long)

    @Query("SELECT * FROM deudas WHERE id = :id")
    suspend fun obtener(id: Long): Deuda?
}

@Dao
interface ObligacionDao {
    @Insert
    suspend fun insertar(obligacion: Obligacion): Long

    @Update
    suspend fun actualizar(obligacion: Obligacion)

    @Delete
    suspend fun eliminar(obligacion: Obligacion)

    @Query("SELECT * FROM obligaciones WHERE activa = 1 ORDER BY diaVencimiento")
    fun observarActivas(): Flow<List<Obligacion>>

    @Query("SELECT * FROM obligaciones WHERE activa = 0 ORDER BY nombre")
    fun observarInactivas(): Flow<List<Obligacion>>

    @Query("UPDATE obligaciones SET activa = :activa WHERE id = :id")
    suspend fun cambiarActiva(id: Long, activa: Boolean)

    @Query("SELECT * FROM obligaciones WHERE id = :id")
    suspend fun obtener(id: Long): Obligacion?
}
